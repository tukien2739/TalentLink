package com.example.talentlink.dto;

import jakarta.validation.constraints.Size;

public record ShortlistForm(
        @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự.") String note,
        String returnTo) {

    public ShortlistForm {
        note = note == null ? "" : note.strip();
    }
}
