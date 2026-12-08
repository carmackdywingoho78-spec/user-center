package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GroupSaveReqDTO {
    @NotBlank
    private String name;
}
