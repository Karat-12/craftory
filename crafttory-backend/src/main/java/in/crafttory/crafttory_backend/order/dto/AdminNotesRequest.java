package in.crafttory.crafttory_backend.order.dto;

import jakarta.validation.constraints.Size;

public record AdminNotesRequest(@Size(max = 10000) String notes) {}
