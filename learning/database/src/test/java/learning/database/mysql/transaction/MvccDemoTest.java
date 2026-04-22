package learning.database.mysql.transaction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class MvccDemoTest {

    @Test
    void loads_mvcc_lab_script() throws Exception {
        assertFalse(MvccDemo.loadMvccLabScript().isBlank());
    }
}
