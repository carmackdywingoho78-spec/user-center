package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GroupUpdateReqDTO {
    @NotBlank
    private String gid;
    @NotBlank
    private String name;
}