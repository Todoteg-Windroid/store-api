package com.todoteg.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPageDTO {
    private List<NotificationDTO> items;
    // ID de la última notificación devuelta; null cuando no quedan más antiguas
    private Long nextCursor;
    private boolean hasMore;
}
