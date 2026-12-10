package org.cyan.core.event.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * What the alias service publishes on alias-created-topic. The producer owns this contract,
 * so field names must match its AliasRegisteredEvent: {"name": "...", "id": 1}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AliasCreatedEvent {
    private Long id;
    private String name;
}