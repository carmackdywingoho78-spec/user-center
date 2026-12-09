package org.example.util;

public final class ShortUriUtil {

    private static final char[] CHARS =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    /** 字符串 → 哈希数字 → 62 进制 */
    public static String generate(String str) {
        int hash = cn.hutool.core.util.HashUtil.murmur32(str.getBytes());
        // murmur32 可能是负数，转成非负的 long
        long num = hash < 0 ? Integer.MAX_VALUE - (long) hash : hash;
        return toBase62(num);
    }

    /** 十进制 → 62 进制：不断除以 62，取余数当一位，和十进制转二进制一个道理 */
    private static String toBase62(long num) {
        StringBuilder sb = new StringBuilder();
        while (num > 0) {
            sb.append(CHARS[(int) (num % 62)]);
            num /= 62;
        }
        return sb.reverse().toString();   // 余数是从低位往高位算的，最后要反转
    }

    public static void main(String[] args) {
        System.out.println(generate("https://www.baidu.com"));
        System.out.println(generate("https://www.baidu.com"));
        System.out.println(generate("https://www.baidu.com1"));
    }
}
