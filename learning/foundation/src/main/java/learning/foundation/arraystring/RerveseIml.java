package learning.foundation.arraystring;

public class RerveseIml {
    public static String reverse(String str) {
        if(str == null) return null;

        char[] chars = str.toCharArray();
        int left = 0;
        int right = chars.length - 1;

        while (left < right) {
            char tmp = chars[left];
            chars[left] = chars[right];
            chars[right] = tmp;

            left++;
            right--;
        }

        return new String(chars);
    }



    public static void main(String[] args) {
        System.out.println(reverse("hello"));

    }
}
