package com.example.talentlink.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import com.example.talentlink.dto.CandidateSearchForm;
import com.example.talentlink.dto.CandidateSearchForm.Sort;
import com.example.talentlink.dto.StudentProfileForm;
import com.example.talentlink.repository.CandidateSearchRepository;
import com.example.talentlink.repository.CandidateSearchRepository.CompletionRows;
import com.example.talentlink.repository.CandidateSearchRepository.ProfileRow;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CandidateSearchServiceTest {

    private final CandidateSearchRepository repository = mock(CandidateSearchRepository.class);
    private final ProfileCompletionService completion = mock(ProfileCompletionService.class);
    private final CandidateSearchService service = new CandidateSearchService(repository, completion);

    @Test
    void ranksAcrossBatchesBeforePaginatingAndUsesIdToBreakTies() {
        var filter = new CandidateSearchForm(null, null, null, null, Sort.COMPLETION, 1);
        var first = LongStream.rangeClosed(1, 128).mapToObj(CandidateSearchServiceTest::row).toList();
        var second = List.of(row(129), row(130));
        when(repository.batch(filter, 0, 128)).thenReturn(first);
        when(repository.batch(filter, 128, 128)).thenReturn(second);
        stubCompletion();

        var page = service.search(filter);

        assertEquals(List.of(130L, 129L, 128L, 127L, 126L, 125L, 124L, 123L, 122L, 121L),
                page.rows().stream().map(CandidateSearchService.Candidate::id).toList());
        assertTrue(page.hasNext());
        verify(repository).completionRows(first.stream().map(ProfileRow::id).toList());
        verify(repository).completionRows(List.of(129L, 130L));
    }

    @Test
    void usesDatabaseOffsetForRecentResultsAndKeepsDatabaseOrder() {
        var filter = new CandidateSearchForm("Java", "Hà Nội", List.of(2L), 3, Sort.RECENT, 2);
        when(repository.recent(filter, 10, 11)).thenReturn(List.of(row(5), row(1)));
        stubCompletion();

        var page = service.search(filter);

        assertEquals(List.of(5L, 1L), page.rows().stream().map(CandidateSearchService.Candidate::id).toList());
        assertFalse(page.hasNext());
    }

    private void stubCompletion() {
        when(repository.completionRows(any())).thenReturn(new CompletionRows(Map.of(), Map.of(), Map.of(), Map.of()));
        when(completion.calculate(any(), any(), any(), any(), any())).thenAnswer(invocation -> {
            StudentProfileForm form = invocation.getArgument(0);
            return new ProfileCompletionService.Completion("130".equals(form.fullName()) ? 100 : 20, List.of());
        });
    }

    private static ProfileRow row(long id) {
        return new ProfileRow(id, new StudentProfileForm(Long.toString(id), null, null, null, null, null),
                LocalDateTime.of(2026, 1, 1, 0, 0));
    }
}
