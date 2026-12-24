package com.tickmate.common.core.utils;

import com.tickmate.common.core.exception.UtilException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.DigestUtils;

/**
 * 加密算法工具类
 *
 * @author hguanchao
 */
@Slf4j
public final class CryptoUtil extends DigestUtils {
    /** 摘要算法名：MD2（历史兼容，安全性低） */
    public static final String MD2 = "MD2";
    /** 摘要算法名：MD5（仅用于非安全场景，如缓存键） */
    public static final String MD5 = "MD5";

    /** 摘要算法名：SHA-1 */
    public static final String SHA1 = "SHA-1";
    /** 摘要算法名：SHA-256 */
    public static final String SHA256 = "SHA-256";
    /** 摘要算法名：SHA-384 */
    public static final String SHA384 = "SHA-384";
    /** 摘要算法名：SHA-512 */
    public static final String SHA512 = "SHA-512";

    /** 对称加密算法名：AES */
    private static final String AES = "AES";
    /** AES 具体工作模式：ECB 模式 + PKCS5 填充 */
    private static final String AES_ALGORITHM = "AES/ECB/PKCS5Padding";

    /** 十六进制字符表，用于把字节数组转成可读的十六进制字符串 */
    public static final char[] HEX_CHARS = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'};

    /** BCrypt 哈希串前缀，用来判断一个密码串是否已是 BCrypt 加密结果 */
    private static final String BCRYPT_PREFIX = "$2";
    /** BCrypt 密码编码器（线程安全，可复用） */
    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private CryptoUtil() {

    }

    /**
     * BCrypt 哈希密码
     *
     * @param raw 明文密码
     * @return String BCrypt 哈希
     */
    public static String bcryptEncode(String raw) {
        if (StrUtil.isBlank(raw)) {
            throw new UtilException("password cannot be empty.");
        }
        return PASSWORD_ENCODER.encode(raw);
    }

    /**
     * BCrypt 校验密码
     *
     * @param raw     明文密码
     * @param encoded 数据库中的哈希
     * @return boolean 是否匹配
     */
    public static boolean bcryptMatches(String raw, String encoded) {
        if (StrUtil.isBlank(raw) || StrUtil.isBlank(encoded)) {
            return false;
        }
        // 非 BCrypt 密文（历史 MD5/SHA1 数据）一律不通过，需重置密码
        if (!encoded.startsWith(BCRYPT_PREFIX)) {
            return false;
        }
        return PASSWORD_ENCODER.matches(raw, encoded);
    }

    /**
     * AES 加密
     *
     * @param raw 明文
     * @param key 密钥
     * @return String 密文
     */
    public static String aesEncode(String raw, String key) {
        try {
            Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), AES)
            );
            byte[] cipherText = cipher.doFinal(raw.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(cipherText);
        } catch (Exception e) {
            log.error("AES加密错误，错误原因：{}", e.getMessage(), e);
            throw new UtilException("AES加密错误");
        }
    }

    /**
     * AES 解密
     *
     * @param encoded 密文
     * @param key     密钥
     * @return String 明文
     */
    public static String aesDecode(String encoded, String key) {
        try {
            Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), AES)
            );
            byte[] cipherText = cipher.doFinal(Base64.getDecoder().decode(encoded));
            return new String(cipherText, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("AES解密错误，错误原因：{}", e.getMessage(), e);
            throw new UtilException("AES解密错误");
        }
    }

    /**
     * 计算 MD5 摘要，并转为16进制字符串
     *
     * @param data 被摘要数据
     * @return MD5摘要的16进制表示
     */
    public static String md5Encode(final String data) {
        return DigestUtils.md5DigestAsHex(data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 计算 MD5 摘要，并转为16进制字符串
     *
     * @param data 被摘要数据
     * @return MD5摘要的16进制表示
     */
    public static String md5Encode(final byte[] data) {
        return DigestUtils.md5DigestAsHex(data);
    }

    /**
     * 计算 MD5 摘要值
     *
     * @param data 被摘要数据
     * @return MD5摘要
     */
    public static byte[] md5Digest(byte[] data) {
        return DigestUtils.md5Digest(data);
    }

    /**
     * 计算 SHA-1 摘要，并转为16进制字符串
     *
     * @param data 被摘要数据
     * @return SHA-1摘要的16进制表示
     */
    public static String sha1Encode(byte[] data) {
        return digestEncode(SHA1, data);
    }

    /**
     * 计算 SHA-1 摘要，并转为16进制字符串
     *
     * @param data 被摘要数据
     * @return SHA-1摘要的16进制表示
     */
    public static String sha1Encode(String data) {
        return digestEncode(SHA1, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 计算 SHA-1 摘要值
     *
     * @param data 被摘要数据
     * @return SHA-1摘要
     */
    public static byte[] sha1Digest(byte[] data) {
        return digestBytes(SHA1, data);
    }

    /**
     * 计算 SHA-256 摘要，并转为16进制字符串
     *
     * @param data 被摘要数据
     * @return SHA-256摘要的16进制表示
     */
    public static String sha256Encode(byte[] data) {
        return digestEncode(SHA256, data);
    }

    /**
     * 计算 SHA-256 摘要，并转为16进制字符串
     *
     * @param data 被摘要数据
     * @return SHA-256摘要的16进制表示
     */
    public static String sha256Encode(String data) {
        return digestEncode(SHA256, data.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 计算 SHA-256 摘要值
     *
     * @param data 被摘要数据
     * @return SHA-256摘要
     */
    public static byte[] sha256Digest(byte[] data) {
        return digestBytes(SHA256, data);
    }

    /**
     * 计算摘要
     *
     * @param algorithm 算法
     * @param bytes     字节
     * @return 摘要字节
     */
    public static byte[] digestBytes(String algorithm, byte[] bytes) {
        return digestInstance(algorithm).digest(bytes);
    }

    /**
     * 计算摘要并转为16进制字符串
     *
     * @param algorithm 算法
     * @param bytes     字节
     * @return 摘要的16进制表示
     */
    public static String digestEncode(String algorithm, byte[] bytes) {
        char[] hexDigest = digestHexChars(algorithm, bytes);
        return new String(hexDigest);
    }

    /**
     * 计算摘要并转为16进制字符数组
     *
     * @param algorithm 算法
     * @param bytes     字节
     * @return char[]
     */
    public static char[] digestHexChars(String algorithm, byte[] bytes) {
        return hexEncode(digestBytes(algorithm, bytes));
    }

    /**
     * 字节数组转为16进制字符数组
     *
     * @param bytes 字节
     * @return char[]
     */
    public static char[] hexEncode(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int b = bytes[i] & 0xff;
            chars[i * 2] = HEX_CHARS[b >>> 4];
            chars[i * 2 + 1] = HEX_CHARS[b & 0xf];
        }
        return chars;
    }

    /**
     * md5 + sha1 加密
     *
     * @param data 被摘要数据
     * @return 摘要的16进制表示
     */
    public static String md5Sha1Encode(String data) {
        return sha1Encode(md5Encode(data));
    }

    /**
     * 获取指定算法的摘要实例
     *
     * @param algorithm 算法名称，如 MD5、SHA-256
     * @return MessageDigest 实例
     * @throws UtilException 找不到对应算法时抛出
     */
    public static MessageDigest digestInstance(String algorithm) {
        try {
            return MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException ex) {
            throw new UtilException("Could not find MessageDigest with algorithm \"" + algorithm + "\"", ex);
        }
    }
}
