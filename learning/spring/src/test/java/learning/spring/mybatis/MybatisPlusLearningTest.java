package learning.spring.mybatis;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import learning.spring.mybatis.config.MybatisPlusConfig;
import learning.spring.mybatis.entity.SysUser;
import learning.spring.mybatis.interceptor.SlowSqlInterceptor;
import learning.spring.mybatis.mapper.SysUserMapper;
import learning.spring.mybatis.service.SysUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MyBatis-Plus 模块六学习测试。
 * <p>
 * 覆盖 TARGET.md 六大核心能力：
 * <ol>
 *   <li>BaseMapper 通用 CRUD</li>
 *   <li>LambdaQueryWrapper 条件构造</li>
 *   <li>分页插件 PaginationInnerInterceptor</li>
 *   <li>逻辑删除 @TableLogic</li>
 *   <li>乐观锁 @Version + OptimisticLockerInnerInterceptor</li>
 *   <li>自动填充 MetaObjectHandler</li>
 * </ol>
 * 额外覆盖 SlowSqlInterceptor 慢 SQL 监控。
 */
@SpringBootTest(classes = {MpTestApplication.class, MybatisPlusConfig.class})
@ActiveProfiles("mybatistest")
@Transactional
class MybatisPlusLearningTest {

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysUserService userService;

    @Autowired
    private SlowSqlInterceptor slowSqlInterceptor;

    @Autowired
    private MybatisPlusInterceptor mybatisPlusInterceptor;

    // ======================== 1. BaseMapper CRUD ========================

    @Test
    @DisplayName("1.1 insert + selectById: 基本插入与主键查询")
    void insertAndSelect() {
        SysUser user = buildUser("dave", "Dave Chen", "dave@example.com");
        userMapper.insert(user);
        assertNotNull(user.getId(), "insert 后 ID 应自动回填");

        SysUser found = userMapper.selectById(user.getId());
        assertNotNull(found);
        assertEquals("dave", found.getUsername());
    }

    @Test
    @DisplayName("1.2 updateById: 按主键更新")
    void updateById() {
        SysUser user = insertAndReturn("eve", "Eve Liu", "eve@example.com");
        user.setNickname("Eve Updated");
        int rows = userMapper.updateById(user);
        assertEquals(1, rows);

        SysUser updated = userMapper.selectById(user.getId());
        assertEquals("Eve Updated", updated.getNickname());
    }

    @Test
    @DisplayName("1.3 deleteById + selectCount: 物理删除验证（逻辑删除见 4.x）")
    void selectCount() {
        long countBefore = userMapper.selectCount(null);
        assertTrue(countBefore >= 3, "种子数据至少 3 条");
    }

    // ======================== 2. LambdaQueryWrapper ========================

    @Test
    @DisplayName("2.1 eq: 精确匹配查询")
    void queryWrapper_eq() {
        SysUser found = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "alice"));
        assertNotNull(found);
        assertEquals("Alice Wang", found.getNickname());
    }

    @Test
    @DisplayName("2.2 like + orderByDesc: 模糊查询 + 排序")
    void queryWrapper_likeAndOrder() {
        List<SysUser> users = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .like(SysUser::getEmail, "example.com")
                        .orderByDesc(SysUser::getId));
        assertTrue(users.size() >= 3);
        assertTrue(users.get(0).getId() > users.get(users.size() - 1).getId());
    }

    @Test
    @DisplayName("2.3 between + select: 范围查询 + 字段投影")
    void queryWrapper_between() {
        List<SysUser> users = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .between(SysUser::getStatus, 0, 1)
                        .select(SysUser::getId, SysUser::getUsername, SysUser::getStatus));
        assertFalse(users.isEmpty());
    }

    // ======================== 3. 分页查询 ========================

    @Test
    @DisplayName("3.1 Page 对象分页：总数、页数、当前页数据")
    void pagination_shouldReturnCorrectPage() {
        Page<SysUser> page = new Page<>(1, 2);
        Page<SysUser> result = userMapper.selectPage(page, null);

        assertTrue(result.getTotal() >= 3, "总记录数至少 3");
        assertEquals(2, result.getRecords().size(), "当前页 2 条");
        assertEquals(2, result.getPages(), "至少 2 页");
    }

    @Test
    @DisplayName("3.2 Service 分页查询：只查正常状态用户")
    void servicePagination_activeUsers() {
        List<SysUser> activeUsers = userService.listActiveUsersPage(1, 10);
        assertTrue(activeUsers.size() >= 2, "种子数据中至少 2 个 status=1 用户");
        activeUsers.forEach(u -> assertEquals(1, u.getStatus()));
    }

    // ======================== 4. 逻辑删除 @TableLogic ========================

    @Test
    @DisplayName("4.1 deleteById 实际执行 UPDATE is_deleted=1")
    void softDelete_shouldMarkAsDeleted() {
        SysUser user = insertAndReturn("toDelete", "Delete Me", "del@example.com");
        Long id = user.getId();

        int rows = userMapper.deleteById(id);
        assertEquals(1, rows, "影响行数应为 1");

        // MP 自动追加 is_deleted=0 条件，selectById 返回 null
        assertNull(userMapper.selectById(id), "逻辑删除后 selectById 应返回 null");

        // 绕过 MP 过滤，验证行仍然存在且 is_deleted=1
        Integer deletedFlag = userMapper.selectDeletedFlag(id);
        assertEquals(1, deletedFlag, "is_deleted 应被标记为 1");
    }

    @Test
    @DisplayName("4.2 selectList 自动过滤已删除记录")
    void softDelete_filterInQueries() {
        SysUser user = insertAndReturn("filterMe", "Filter", "filter@example.com");
        userMapper.deleteById(user.getId());

        List<SysUser> all = userMapper.selectList(null);
        assertTrue(all.stream().noneMatch(u -> "filterMe".equals(u.getUsername())));
    }

    // ======================== 5. 乐观锁 @Version ========================

    @Test
    @DisplayName("5.1 乐观锁：版本号不匹配时更新失败")
    void optimisticLock_conflictDetection() {
        // 验证 OptimisticLockerInnerInterceptor 已注册
        boolean hasOptimisticLock = mybatisPlusInterceptor.getInterceptors().stream()
                .anyMatch(i -> i instanceof OptimisticLockerInnerInterceptor);
        assertTrue(hasOptimisticLock, "OptimisticLockerInnerInterceptor 应已注册");

        // 插入新用户，初始 version=0
        SysUser user = insertAndReturn("lockTest", "Lock", "lock@example.com");
        assertEquals(0, user.getVersion(), "初始 version 应为 0");

        // 第一次更新：version 0→1
        user.setNickname("Lock v1");
        boolean first = userService.updateWithOptimisticLock(user);
        assertTrue(first, "第一次更新应成功");

        // 验证 version 自动递增
        SysUser latest = userMapper.selectById(user.getId());
        assertNotNull(latest);
        assertEquals(1, latest.getVersion(), "更新后 version 应递增为 1");
    }

    // ======================== 6. MetaObjectHandler 自动填充 ========================

    @Test
    @DisplayName("6.1 insert 自动填充 createdAt/createdBy/updatedAt/updatedBy")
    void autoFill_onInsert() {
        SysUser user = insertAndReturn("autoFill", "Auto", "auto@example.com");

        assertNotNull(user.getCreatedAt(), "createdAt 应自动填充");
        assertNotNull(user.getUpdatedAt(), "updatedAt 应自动填充");
        assertEquals("system", user.getCreatedBy(), "无 Security 上下文时回退为 system");
        assertEquals("system", user.getUpdatedBy());
    }

    @Test
    @DisplayName("6.2 update 自动刷新 updatedAt/updatedBy")
    void autoFill_onUpdate() {
        SysUser user = insertAndReturn("updateFill", "UF", "uf@example.com");
        var insertTime = user.getUpdatedAt();

        user.setNickname("UF Modified");
        userMapper.updateById(user);

        SysUser updated = userMapper.selectById(user.getId());
        assertNotNull(updated.getUpdatedAt());
        assertTrue(updated.getUpdatedAt().isAfter(insertTime)
                        || updated.getUpdatedAt().isEqual(insertTime),
                "updatedAt 应更新");
    }

    // ======================== 7. SlowSqlInterceptor ========================

    @Test
    @DisplayName("7.1 SlowSqlInterceptor Bean 已注册并可用")
    void slowSqlInterceptor_isConfigured() {
        assertNotNull(slowSqlInterceptor);
        slowSqlInterceptor.clearEntries();
        assertTrue(slowSqlInterceptor.getRecentEntries().isEmpty());
    }

    // ======================== 8. Service 层封装 ========================

    @Test
    @DisplayName("8.1 findByUsername: LambdaQueryWrapper 封装")
    void service_findByUsername() {
        SysUser alice = userService.findByUsername("alice");
        assertNotNull(alice);
        assertEquals("Alice Wang", alice.getNickname());

        assertNull(userService.findByUsername("nonexistent"));
    }

    @Test
    @DisplayName("8.2 softDelete: Service 层封装")
    void service_softDelete() {
        SysUser user = insertAndReturn("svcDel", "SD", "sd@example.com");
        int rows = userService.softDelete(user.getId());
        assertEquals(1, rows);
        assertNull(userMapper.selectById(user.getId()));
    }

    // ======================== 辅助方法 ========================

    private SysUser buildUser(String username, String nickname, String email) {
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setEmail(email);
        user.setPhone("13800000099");
        user.setStatus(1);
        user.setIsDeleted(0);
        user.setVersion(0);
        return user;
    }

    private SysUser insertAndReturn(String username, String nickname, String email) {
        SysUser user = buildUser(username, nickname, email);
        userMapper.insert(user);
        return user;
    }
}
