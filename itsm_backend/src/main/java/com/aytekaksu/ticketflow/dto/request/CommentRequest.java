package com.aytekaksu.ticketflow.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record CommentRequest(
   @NotBlank(message = "Comment content can not be left blank.")
   String content,
   @JsonProperty("isInternal")
   Boolean isInternal
) {}