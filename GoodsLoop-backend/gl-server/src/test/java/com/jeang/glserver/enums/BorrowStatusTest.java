package com.jeang.glserver.enums;

import com.jeang.glcommon.enumeration.BorrowStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 借用状态机单元测试（正常 + 边界）
 */
class BorrowStatusTest {

    @Test
    @DisplayName("待借出可流转到借用中、已取消、已驳回")
    void pendingCanTransitToValidTargets() {
        assertTrue(BorrowStatus.PENDING.canTransitTo(BorrowStatus.BORROWED));
        assertTrue(BorrowStatus.PENDING.canTransitTo(BorrowStatus.CANCELLED));
        assertTrue(BorrowStatus.PENDING.canTransitTo(BorrowStatus.REJECTED));
        assertFalse(BorrowStatus.PENDING.canTransitTo(BorrowStatus.RETURNED));
    }

    @Test
    @DisplayName("借用中先进入待确认归还，再由管理员确认已归还")
    void borrowedNeedsReturnRequest() {
        assertTrue(BorrowStatus.BORROWED.canTransitTo(BorrowStatus.RETURN_REQUESTED));
        assertFalse(BorrowStatus.BORROWED.canTransitTo(BorrowStatus.RETURNED));
        assertFalse(BorrowStatus.BORROWED.canTransitTo(BorrowStatus.CANCELLED));
        assertTrue(BorrowStatus.RETURN_REQUESTED.canTransitTo(BorrowStatus.RETURNED));
    }

    @Test
    @DisplayName("终态不允许再次流转")
    void terminalStatusCannotTransit() {
        for (BorrowStatus terminal : new BorrowStatus[]{
                BorrowStatus.RETURNED, BorrowStatus.CANCELLED, BorrowStatus.REJECTED}) {
            for (BorrowStatus target : BorrowStatus.values()) {
                assertFalse(terminal.canTransitTo(target));
            }
        }
    }

    @Test
    @DisplayName("非法编码与空值返回 null，描述回退为未知")
    void unknownCodeBoundary() {
        assertNull(BorrowStatus.of(null));
        assertNull(BorrowStatus.of(99));
        assertNull(BorrowStatus.of(-1));
        assertEquals("未知", BorrowStatus.descOf(99));
        assertEquals("借用中", BorrowStatus.descOf(1));
    }
}
