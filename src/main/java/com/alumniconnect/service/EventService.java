package com.alumniconnect.service;

import com.alumniconnect.dto.EventForm;
import com.alumniconnect.entity.Event;
import com.alumniconnect.entity.EventRegistration;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.NotificationType;
import com.alumniconnect.entity.enums.RegistrationStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.EventRegistrationRepository;
import com.alumniconnect.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EventRegistrationRepository eventRegistrationRepository;
    private final NotificationService notificationService;
    private final EngagementService engagementService;

    @Transactional(readOnly = true)
    public List<Event> upcomingEvents() {
        return eventRepository.findByEventDateAfterAndActiveTrueOrderByEventDateAsc(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<Event> upcomingEvents(int limit) {
        return eventRepository.findTop3ByEventDateAfterAndActiveTrueOrderByEventDateAsc(LocalDateTime.now())
                .stream().limit(limit).toList();
    }

    @Transactional(readOnly = true)
    public List<Event> pastEvents() {
        return eventRepository.findByEventDateBeforeOrderByEventDateDesc(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<Event> allEvents() {
        return eventRepository.findAllByOrderByEventDateDesc();
    }

    @Transactional(readOnly = true)
    public List<Event> search(String keyword) {
        return eventRepository.search(keyword == null || keyword.isBlank() ? null : keyword.trim());
    }

    @Transactional(readOnly = true)
    public Event getEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
    }

    @Transactional
    public Event createEvent(EventForm form, User creator) {
        if (creator.getRole() != Role.ADMIN && creator.getRole() != Role.ALUMNI) {
            throw new BusinessException("Only administrators and alumni can create events.");
        }
        validateDates(form);
        Event event = Event.builder()
                .title(form.getTitle().trim())
                .description(form.getDescription().trim())
                .eventDate(form.getEventDate())
                .endDate(form.getEndDate())
                .location(form.getLocation().trim())
                .category(form.getCategory() == null || form.getCategory().isBlank() ? "Networking" : form.getCategory())
                .capacity(form.getCapacity())
                .createdBy(creator)
                .active(true)
                .build();
        eventRepository.save(event);
        engagementService.log(creator, "EVENT", creator.getFullName() + " created the event " + event.getTitle());
        return event;
    }

    @Transactional
    public Event updateEvent(Long eventId, EventForm form, User actor) {
        Event event = getEvent(eventId);
        requireManager(event, actor);
        validateDates(form);
        event.setTitle(form.getTitle().trim());
        event.setDescription(form.getDescription().trim());
        event.setEventDate(form.getEventDate());
        event.setEndDate(form.getEndDate());
        event.setLocation(form.getLocation().trim());
        event.setCategory(form.getCategory());
        event.setCapacity(form.getCapacity());
        eventRepository.save(event);
        return event;
    }

    @Transactional
    public void deleteEvent(Long eventId, User actor) {
        Event event = getEvent(eventId);
        requireManager(event, actor);
        eventRepository.delete(event);
        engagementService.log(actor, actor.getRole() == Role.ADMIN ? "MODERATION" : "EVENT",
                actor.getFullName() + " deleted the event " + event.getTitle());
    }

    @Transactional
    public EventRegistration register(User user, Long eventId) {
        Event event = getEvent(eventId);
        if (!event.isActive()) {
            throw new BusinessException("This event is no longer available.");
        }
        if (event.isPast()) {
            throw new BusinessException("Registration is closed because this event has already taken place.");
        }
        EventRegistration existing = eventRegistrationRepository.findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        if (existing != null && existing.getStatus() == RegistrationStatus.REGISTERED) {
            throw new BusinessException("You are already registered for this event.");
        }
        if (event.isFull()) {
            throw new BusinessException("This event is fully booked.");
        }
        EventRegistration registration;
        if (existing != null) {
            existing.setStatus(RegistrationStatus.REGISTERED);
            existing.setRegistrationDate(LocalDateTime.now());
            registration = eventRegistrationRepository.save(existing);
        } else {
            registration = eventRegistrationRepository.save(EventRegistration.builder()
                    .event(event)
                    .user(user)
                    .status(RegistrationStatus.REGISTERED)
                    .build());
        }
        notificationService.notify(user,
                "You are registered for " + event.getTitle() + " on " + event.getEventDate().toLocalDate() + ".",
                NotificationType.EVENT, "/events");
        engagementService.log(user, "EVENT_REGISTRATION",
                user.getFullName() + " registered for " + event.getTitle());
        return registration;
    }

    @Transactional
    public void cancelRegistration(User user, Long eventId) {
        EventRegistration registration = eventRegistrationRepository.findByEventIdAndUserId(eventId, user.getId())
                .orElseThrow(() -> new BusinessException("You are not registered for this event."));
        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new BusinessException("Your registration is already cancelled.");
        }
        registration.setStatus(RegistrationStatus.CANCELLED);
        eventRegistrationRepository.save(registration);
        engagementService.log(user, "EVENT_REGISTRATION",
                user.getFullName() + " cancelled their registration for " + registration.getEvent().getTitle());
    }

    @Transactional(readOnly = true)
    public boolean isRegistered(Long eventId, Long userId) {
        return eventRegistrationRepository.findByEventIdAndUserId(eventId, userId)
                .map(r -> r.getStatus() == RegistrationStatus.REGISTERED)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public List<EventRegistration> registrations(Long eventId, User actor) {
        Event event = getEvent(eventId);
        requireManager(event, actor);
        return eventRegistrationRepository.findByEventIdOrderByRegistrationDateAsc(eventId);
    }

    @Transactional(readOnly = true)
    public List<EventRegistration> myRegistrations(Long userId) {
        return eventRegistrationRepository.findByUserIdOrderByRegistrationDateDesc(userId);
    }

    @Transactional(readOnly = true)
    public long registrationCount(Long eventId) {
        return eventRegistrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.REGISTERED);
    }

    @Transactional(readOnly = true)
    public long totalRegistrations() {
        return eventRegistrationRepository.countByStatus(RegistrationStatus.REGISTERED);
    }

    @Transactional(readOnly = true)
    public long upcomingCount() {
        return eventRepository.countByEventDateAfter(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public long totalEvents() {
        return eventRepository.count();
    }

    private void validateDates(EventForm form) {
        if (form.getEventDate() == null || form.getEventDate().isBefore(LocalDateTime.now())) {
            throw new BusinessException("The event date must be in the future.");
        }
        if (form.getEndDate() != null && form.getEndDate().isBefore(form.getEventDate())) {
            throw new BusinessException("The end time cannot be before the start time.");
        }
    }

    private void requireManager(Event event, User actor) {
        boolean creator = event.getCreatedBy().getId().equals(actor.getId());
        if (!creator && actor.getRole() != Role.ADMIN) {
            throw new BusinessException("You are not allowed to manage this event.");
        }
    }
}
