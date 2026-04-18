package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ConversationDetailVo {

    private Long conversationId;
    private List<MessageVo> messages;
}
