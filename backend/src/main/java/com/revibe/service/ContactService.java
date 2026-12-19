package com.revibe.service;

import com.revibe.dto.ContactDtos.ContactRequest;
import com.revibe.dto.ContactDtos.NewsletterRequest;
import com.revibe.entity.ContactMessage;
import com.revibe.entity.NewsletterSubscriber;
import com.revibe.exception.ConflictException;
import com.revibe.repository.ContactMessageRepository;
import com.revibe.repository.NewsletterSubscriberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContactService {

    private final ContactMessageRepository contactRepository;
    private final NewsletterSubscriberRepository newsletterRepository;

    public ContactService(ContactMessageRepository contactRepository, NewsletterSubscriberRepository newsletterRepository) {
        this.contactRepository = contactRepository;
        this.newsletterRepository = newsletterRepository;
    }

    @Transactional
    public void saveMessage(ContactRequest req) {
        ContactMessage m = new ContactMessage();
        m.setName(req.name().trim());
        m.setEmail(req.email().trim().toLowerCase());
        m.setMessage(req.message().trim());
        contactRepository.save(m);
    }

    @Transactional
    public void subscribe(NewsletterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (newsletterRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("You are already subscribed. Thank you!");
        }
        NewsletterSubscriber s = new NewsletterSubscriber();
        s.setEmail(email);
        newsletterRepository.save(s);
    }
}
