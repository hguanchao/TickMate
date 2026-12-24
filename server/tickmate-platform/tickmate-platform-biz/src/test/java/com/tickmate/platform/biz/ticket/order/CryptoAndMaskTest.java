package com.tickmate.platform.biz.ticket.order;

import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.platform.api.ticket.entity.OrderVisitor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 证件号安全链路单测：AES 加密可还原 + 展示脱敏
 *
 * @author hguanchao
 */
class CryptoAndMaskTest {

    private static final String KEY = "TickMateDemo2026";

    @Test
    @DisplayName("证件号 AES 加密后可解密还原")
    void aesEncodeDecodeRoundTrip() {
        String idCard = "440101199001011234";
        String cipher = CryptoUtil.aesEncode(idCard, KEY);
        assertNotEquals(idCard, cipher);
        assertEquals(idCard, CryptoUtil.aesDecode(cipher, KEY));
    }

    @Test
    @DisplayName("同一明文加密结果确定性（幂等演示用 ECB 模式，仅演示环境）")
    void aesEncodeDeterministic() {
        String idCard = "440101199001011234";
        assertEquals(CryptoUtil.aesEncode(idCard, KEY), CryptoUtil.aesEncode(idCard, KEY));
    }

    @Test
    @DisplayName("脱敏展示：保留前 3 位与后 4 位，中间以星号覆盖")
    void maskIdCardKeepsHeadAndTail() {
        String masked = OrderVisitor.maskIdCard("440101199001011234");
        assertEquals("440***********1234", masked);
        assertFalse(masked.contains("1990"));
    }

    @Test
    @DisplayName("脱敏兜底：空值与过短证件号返回固定掩码")
    void maskIdCardFallback() {
        assertEquals("****", OrderVisitor.maskIdCard(null));
        assertEquals("****", OrderVisitor.maskIdCard("1234567"));
        assertTrue(OrderVisitor.maskIdCard("12345678").startsWith("123"));
    }
}
