package com.example.talentlink.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.example.talentlink.dto.CandidateSearchForm;
import com.example.talentlink.dto.CandidateSearchForm.Sort;
import com.example.talentlink.repository.CandidateSearchRepository;
import com.example.talentlink.repository.CandidateSearchRepository.ProfileRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CandidateSearchService {

    private static final int PAGE_SIZE = 10;
    private static final int BATCH_SIZE = 128;
    private static final Comparator<Candidate> BY_COMPLETION = Comparator.comparingInt(Candidate::completion)
            .thenComparing(Candidate::updatedAt).thenComparingLong(Candidate::id).reversed();

    private final CandidateSearchRepository candidates;
    private final ProfileCompletionService completion;

    public CandidateSearchService(CandidateSearchRepository candidates, ProfileCompletionService completion) {
        this.candidates = candidates;
        this.completion = completion;
    }

    @Transactional(readOnly = true)
    public Page search(CandidateSearchForm filter) {
        long offset = ((long) filter.page() - 1) * PAGE_SIZE;
        if (filter.sort() == Sort.RECENT) {
            var rows = candidates.recent(filter, offset, PAGE_SIZE + 1);
            return page(score(rows), 0);
        }
        // Preserve the existing Java validation rules for completion, including legacy records.
        // Load inputs in batches, retain only result projections and rank before choosing the page.
        List<Candidate> ranked = new ArrayList<>();
        long afterId = 0;
        List<ProfileRow> batch;
        do {
            batch = candidates.batch(filter, afterId, BATCH_SIZE);
            if (!batch.isEmpty()) {
                ranked.addAll(score(batch));
                afterId = batch.get(batch.size() - 1).id();
            }
        } while (batch.size() == BATCH_SIZE);
        ranked.sort(BY_COMPLETION);
        return page(ranked, offset);
    }

    private List<Candidate> score(List<ProfileRow> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        var data = candidates.completionRows(rows.stream().map(ProfileRow::id).toList());
        return rows.stream().map(row -> {
            long id = row.id();
            var form = row.profile();
            int percentage = completion.calculate(form, data.educations().getOrDefault(id, List.of()),
                    data.skills().getOrDefault(id, List.of()), data.projects().getOrDefault(id, List.of()),
                    data.certificates().getOrDefault(id, List.of())).percentage();
            return new Candidate(id, form.fullName(), form.desiredPosition(), form.preferredLocation(),
                    row.updatedAt(), percentage);
        }).toList();
    }

    private static Page page(List<Candidate> rows, long offset) {
        int start = (int) Math.min(offset, rows.size());
        int end = (int) Math.min(offset + PAGE_SIZE, rows.size());
        return new Page(List.copyOf(rows.subList(start, end)), end < rows.size());
    }

    public record Candidate(long id, String fullName, String desiredPosition, String preferredLocation,
            LocalDateTime updatedAt, int completion) {}

    public record Page(List<Candidate> rows, boolean hasNext) {}
}
