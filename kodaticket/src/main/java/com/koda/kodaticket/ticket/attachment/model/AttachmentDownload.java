package com.koda.kodaticket.ticket.attachment.model;

import org.springframework.core.io.Resource;

public record AttachmentDownload(
    TicketAttachment metadata,

    Resource resource) {
}