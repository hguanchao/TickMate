package com.tickmate.platform.biz.ticket.rag;

import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.biz.ticket.job.JobService;
import com.tickmate.platform.biz.ticket.mapper.PolicyIndexStateMapper;
import com.tickmate.platform.biz.ticket.mapper.PolicyIndexVersionMapper;
import com.tickmate.platform.biz.ticket.rag.job.PolicyIndexJobTypes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PolicyIndexServiceTest {

    @Mock
    private PolicyIndexVersionMapper versionMapper;
    @Mock
    private PolicyIndexStateMapper stateMapper;
    @Mock
    private JobService jobService;

    @InjectMocks
    private PolicyIndexService service;

    @Test
    void activeVersionMustBeReady() {
        PolicyIndexVersion version = new PolicyIndexVersion();
        version.setId(1L);
        version.setStatus(PolicyIndexVersion.STATUS_BUILDING);
        when(stateMapper.selectActiveVersionId()).thenReturn(1L);
        when(versionMapper.selectById(1L)).thenReturn(version);

        assertNull(service.activeVersion());
    }

    @Test
    void activateShouldSwitchPointerAfterMarkingReady() {
        when(versionMapper.markReady(1L, 8)).thenReturn(1);
        when(stateMapper.activate(1L)).thenReturn(1);

        service.activate(1L, 8);

        verify(versionMapper).markReady(1L, 8);
        verify(stateMapper).activate(1L);
    }

    @Test
    void enqueueRebuildShouldCreateVersionAndJob() {
        when(versionMapper.insert(org.mockito.ArgumentMatchers.any(PolicyIndexVersion.class)))
                .thenAnswer(inv -> {
                    PolicyIndexVersion version = inv.getArgument(0);
                    assertSame(PolicyIndexVersion.STATUS_BUILDING, version.getStatus());
                    return 1;
                });

        service.enqueueRebuild();

        verify(jobService).enqueue(
                org.mockito.ArgumentMatchers.eq(PolicyIndexJobTypes.BUILD),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
    }
}
