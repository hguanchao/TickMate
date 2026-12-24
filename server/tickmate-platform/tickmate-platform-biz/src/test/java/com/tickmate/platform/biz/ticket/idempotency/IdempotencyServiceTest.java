package com.tickmate.platform.biz.ticket.idempotency;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.platform.api.ticket.entity.IdempotencyRecord;
import com.tickmate.platform.biz.ticket.mapper.IdempotencyRecordMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    @Mock
    private IdempotencyRecordMapper recordMapper;

    @InjectMocks
    private IdempotencyService service;

    @Test
    void firstRequestShouldAcquireByInsert() {
        when(recordMapper.insertIfAbsent(any(IdempotencyRecord.class))).thenReturn(1);

        IdempotencyService.IdempotencyClaim claim =
                service.claim("000000", 1L, "ORDER_CONFIRM", "key-1", "hash-1");

        assertTrue(claim.acquired());
        assertTrue(claim.record().getStatus().equals(IdempotencyRecord.STATUS_PROCESSING));
    }

    @Test
    void completedRequestShouldReturnExistingRecord() {
        IdempotencyRecord existing = record("hash-1", IdempotencyRecord.STATUS_DONE);
        existing.setResourceId(100L);
        when(recordMapper.insertIfAbsent(any(IdempotencyRecord.class))).thenReturn(0);
        when(recordMapper.selectByKey("000000", 1L, "ORDER_CONFIRM", "key-1")).thenReturn(existing);

        IdempotencyService.IdempotencyClaim claim =
                service.claim("000000", 1L, "ORDER_CONFIRM", "key-1", "hash-1");

        assertFalse(claim.acquired());
        assertTrue(claim.record().getResourceId() == 100L);
    }

    @Test
    void sameKeyWithDifferentPayloadShouldReject() {
        when(recordMapper.insertIfAbsent(any(IdempotencyRecord.class))).thenReturn(0);
        when(recordMapper.selectByKey("000000", 1L, "ORDER_CONFIRM", "key-1"))
                .thenReturn(record("hash-other", IdempotencyRecord.STATUS_DONE));

        assertThrows(ServiceException.class,
                () -> service.claim("000000", 1L, "ORDER_CONFIRM", "key-1", "hash-1"));
    }

    private IdempotencyRecord record(String hash, String status) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setId(9L);
        record.setRequestHash(hash);
        record.setStatus(status);
        return record;
    }
}
