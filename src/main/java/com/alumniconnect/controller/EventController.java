package com.alumniconnect.controller;

import com.alumniconnect.dto.EventForm;
import com.alumniconnect.entity.Event;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.RegistrationStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.EventService;
import com.alumniconnect.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.Set;

@Controller
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final UserService userService;

    @GetMapping("/events")
    public String events(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        User current = userService.getById(principal.getId());
        Set<Long> registeredEventIds = new HashSet<>();
        eventService.myRegistrations(current.getId()).stream()
                .filter(r -> r.getStatus() == RegistrationStatus.REGISTERED)
                .forEach(r -> registeredEventIds.add(r.getEvent().getId()));
        model.addAttribute("upcomingEvents", eventService.upcomingEvents());
        model.addAttribute("pastEvents", eventService.pastEvents());
        model.addAttribute("registeredEventIds", registeredEventIds);
        model.addAttribute("myRegistrations", eventService.myRegistrations(current.getId()));
        model.addAttribute("canCreate", current.getRole() == Role.ADMIN || current.getRole() == Role.ALUMNI);
        return "events/list";
    }

    @GetMapping("/events/{id}")
    public String eventDetail(@PathVariable Long id,
                              @AuthenticationPrincipal UserPrincipal principal,
                              Model model) {
        User current = userService.getById(principal.getId());
        Event event = eventService.getEvent(id);
        boolean canManage = current.getRole() == Role.ADMIN || event.getCreatedBy().getId().equals(current.getId());
        model.addAttribute("event", event);
        model.addAttribute("registered", eventService.isRegistered(id, current.getId()));
        model.addAttribute("registrationCount", eventService.registrationCount(id));
        model.addAttribute("canManage", canManage);
        model.addAttribute("canCreate", current.getRole() == Role.ADMIN || current.getRole() == Role.ALUMNI);
        return "events/detail";
    }

    @GetMapping("/events/new")
    public String newEvent(@AuthenticationPrincipal UserPrincipal principal, Model model,
                           RedirectAttributes redirectAttributes) {
        User current = userService.getById(principal.getId());
        if (current.getRole() != Role.ADMIN && current.getRole() != Role.ALUMNI) {
            redirectAttributes.addFlashAttribute("error", "Only administrators and alumni can create events.");
            return "redirect:/events";
        }
        model.addAttribute("eventForm", new EventForm());
        model.addAttribute("editing", false);
        return "events/form";
    }

    @PostMapping("/events")
    public String createEvent(@Valid @ModelAttribute("eventForm") EventForm eventForm,
                              BindingResult bindingResult,
                              @AuthenticationPrincipal UserPrincipal principal,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("editing", false);
            return "events/form";
        }
        try {
            Event event = eventService.createEvent(eventForm, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Event published successfully.");
            return "redirect:/events/" + event.getId();
        } catch (BusinessException ex) {
            model.addAttribute("editing", false);
            model.addAttribute("error", ex.getMessage());
            return "events/form";
        }
    }

    @GetMapping("/events/{id}/edit")
    public String editEvent(@PathVariable Long id,
                            @AuthenticationPrincipal UserPrincipal principal,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        User current = userService.getById(principal.getId());
        Event event = eventService.getEvent(id);
        if (!event.getCreatedBy().getId().equals(current.getId()) && current.getRole() != Role.ADMIN) {
            redirectAttributes.addFlashAttribute("error", "You are not allowed to edit this event.");
            return "redirect:/events/" + id;
        }
        EventForm form = new EventForm();
        form.setTitle(event.getTitle());
        form.setDescription(event.getDescription());
        form.setEventDate(event.getEventDate());
        form.setEndDate(event.getEndDate());
        form.setLocation(event.getLocation());
        form.setCategory(event.getCategory());
        form.setCapacity(event.getCapacity());
        model.addAttribute("eventForm", form);
        model.addAttribute("event", event);
        model.addAttribute("editing", true);
        return "events/form";
    }

    @PostMapping("/events/{id}/edit")
    public String updateEvent(@PathVariable Long id,
                              @Valid @ModelAttribute("eventForm") EventForm eventForm,
                              BindingResult bindingResult,
                              @AuthenticationPrincipal UserPrincipal principal,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("event", eventService.getEvent(id));
            model.addAttribute("editing", true);
            return "events/form";
        }
        try {
            eventService.updateEvent(id, eventForm, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Event updated.");
            return "redirect:/events/" + id;
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/events/" + id + "/edit";
        }
    }

    @PostMapping("/events/{id}/delete")
    public String deleteEvent(@PathVariable Long id,
                              @AuthenticationPrincipal UserPrincipal principal,
                              RedirectAttributes redirectAttributes) {
        try {
            eventService.deleteEvent(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Event deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/events";
    }

    @PostMapping("/events/{id}/register")
    public String register(@PathVariable Long id,
                           @AuthenticationPrincipal UserPrincipal principal,
                           RedirectAttributes redirectAttributes) {
        try {
            eventService.register(userService.getById(principal.getId()), id);
            redirectAttributes.addFlashAttribute("success", "You are registered. See you there!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/events/" + id;
    }

    @PostMapping("/events/{id}/cancel")
    public String cancel(@PathVariable Long id,
                         @AuthenticationPrincipal UserPrincipal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            eventService.cancelRegistration(userService.getById(principal.getId()), id);
            redirectAttributes.addFlashAttribute("success", "Your registration has been cancelled.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/events/" + id;
    }

    @GetMapping("/events/{id}/registrations")
    public String registrations(@PathVariable Long id,
                                @AuthenticationPrincipal UserPrincipal principal,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("event", eventService.getEvent(id));
            model.addAttribute("registrations", eventService.registrations(id, userService.getById(principal.getId())));
            return "events/registrations";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/events";
        }
    }
}
