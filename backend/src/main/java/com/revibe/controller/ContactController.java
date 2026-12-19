package com.revibe.controller;

import com.revibe.dto.CommonDtos.MessageResponse;
import com.revibe.dto.ContactDtos.ContactRequest;
import com.revibe.dto.ContactDtos.NewsletterRequest;
import com.revibe.service.ContactService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Public forms: "Contact us" page and the newsletter box on the home page. */
@RestController
public class ContactController {

    private final ContactService contactService;

    public ContactController(ContactService contactService) {
        this.contactService = contactService;
    }

    @PostMapping("/api/contact")
    public ResponseEntity<MessageResponse> contact(@Valid @RequestBody ContactRequest req) {
        contactService.saveMessage(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Thanks for reaching out! We will reply soon."));
    }

    @PostMapping("/api/newsletter")
    public ResponseEntity<MessageResponse> subscribe(@Valid @RequestBody NewsletterRequest req) {
        contactService.subscribe(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("You are subscribed. Welcome to ReVibe!"));
    }
}
