package org.example.webback.module.audit.dto;

import jakarta.validation.constraints.NotBlank;

public class NoteRequest {
    @NotBlank(message = "note 不能为空")
    private String note;

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}

