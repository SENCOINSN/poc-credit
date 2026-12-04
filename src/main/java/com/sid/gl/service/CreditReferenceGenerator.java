package com.sid.gl.service;

import com.sid.gl.repositories.CreditApplicationRepository;
import java.time.Year;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

/**
 * Génère une référence métier unique : CR-YYYY-NNNNNN
 */
@Component
public class CreditReferenceGenerator {

    private final CreditApplicationRepository creditApplicationRepository;
    private final AtomicLong sequence = new AtomicLong(-1);

    public CreditReferenceGenerator(CreditApplicationRepository creditApplicationRepository) {
        this.creditApplicationRepository = creditApplicationRepository;
    }

    public synchronized String nextReference() {
        if (sequence.get() < 0) {
            sequence.set(creditApplicationRepository.count());
        }
        String reference;
        do {
            long next = sequence.incrementAndGet();
            reference = "CR-%d-%06d".formatted(Year.now().getValue(), next);
        } while (creditApplicationRepository.existsByReference(reference));
        return reference;
    }
}
