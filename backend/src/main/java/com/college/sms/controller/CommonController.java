package com.college.sms.controller;

import com.college.sms.model.*;
import com.college.sms.service.ContentService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

/** Read-only endpoints open to every logged-in user (admin, teacher, student). */
@RestController
@RequestMapping("/api")
public class CommonController {
    private final ContentService content;

    public CommonController(ContentService content) { this.content = content; }

    @GetMapping("/events") public List<Event> events() { return content.events(); }
    @GetMapping("/announcements") public List<Announcement> announcements() { return content.announcements(); }
}
