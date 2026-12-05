package com.college.sms.service;

import com.college.sms.dto.Dtos.*;
import com.college.sms.exception.ApiException;
import com.college.sms.model.*;
import com.college.sms.repository.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Events and announcements. Reading is open to every logged-in user; writing is admin-only (see controllers). */
@Service
public class ContentService {
    private final EventRepository events;
    private final AnnouncementRepository announcements;

    public ContentService(EventRepository events, AnnouncementRepository announcements) {
        this.events = events;
        this.announcements = announcements;
    }

    public List<Event> events() { return events.findAllByOrderByEventDateDesc(); }

    public Event addEvent(EventRequest r) { return events.save(apply(new Event(), r)); }

    public Event updateEvent(Long id, EventRequest r) {
        return events.save(apply(events.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Event not found.")), r));
    }

    public void deleteEvent(Long id) {
        if (!events.existsById(id)) throw new ApiException(HttpStatus.NOT_FOUND, "Event not found.");
        events.deleteById(id);
    }

    public List<Announcement> announcements() { return announcements.findAllByOrderByCreatedAtDesc(); }

    public Announcement addAnnouncement(AnnouncementRequest r) { return announcements.save(apply(new Announcement(), r)); }

    public Announcement updateAnnouncement(Long id, AnnouncementRequest r) {
        return announcements.save(apply(announcements.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Announcement not found.")), r));
    }

    public void deleteAnnouncement(Long id) {
        if (!announcements.existsById(id)) throw new ApiException(HttpStatus.NOT_FOUND, "Announcement not found.");
        announcements.deleteById(id);
    }

    private Event apply(Event e, EventRequest r) {
        e.setTitle(r.title().trim());
        e.setDescription(r.description());
        e.setEventDate(r.eventDate());
        e.setVenue(r.venue());
        return e;
    }

    private Announcement apply(Announcement a, AnnouncementRequest r) {
        a.setTitle(r.title().trim());
        a.setMessage(r.message());
        return a;
    }
}
