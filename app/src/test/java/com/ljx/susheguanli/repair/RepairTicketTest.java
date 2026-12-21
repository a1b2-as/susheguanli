package com.ljx.susheguanli.repair;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.ljx.susheguanli.data.entity.RepairTicket;

import org.junit.Test;

public class RepairTicketTest {

    @Test
    public void stateMachine_allowsValidTransitionsAndBlocksClosed() {
        assertTrue(RepairTicket.canTransition(RepairTicket.STATUS_PENDING, RepairTicket.STATUS_IN_PROGRESS));
        assertTrue(RepairTicket.canTransition(RepairTicket.STATUS_IN_PROGRESS, RepairTicket.STATUS_COMPLETED));
        assertTrue(RepairTicket.canTransition(RepairTicket.STATUS_COMPLETED, RepairTicket.STATUS_CLOSED));
        assertTrue(RepairTicket.canTransition(RepairTicket.STATUS_COMPLETED, RepairTicket.STATUS_IN_PROGRESS));

        assertFalse(RepairTicket.canTransition(RepairTicket.STATUS_PENDING, RepairTicket.STATUS_PENDING));
        assertFalse(RepairTicket.canTransition(RepairTicket.STATUS_PENDING, RepairTicket.STATUS_COMPLETED));
        assertFalse(RepairTicket.canTransition(RepairTicket.STATUS_CLOSED, RepairTicket.STATUS_PENDING));
        assertFalse(RepairTicket.canTransition(RepairTicket.STATUS_CLOSED, RepairTicket.STATUS_IN_PROGRESS));

        assertEquals("待受理", RepairTicket.statusLabel(RepairTicket.STATUS_PENDING));
        assertEquals("处理中", RepairTicket.statusLabel(RepairTicket.STATUS_IN_PROGRESS));
        assertEquals("已完工", RepairTicket.statusLabel(RepairTicket.STATUS_COMPLETED));
        assertEquals("已关闭", RepairTicket.statusLabel(RepairTicket.STATUS_CLOSED));
    }
}
