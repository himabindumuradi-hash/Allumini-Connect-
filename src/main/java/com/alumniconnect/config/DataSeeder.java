package com.alumniconnect.config;

import com.alumniconnect.entity.*;
import com.alumniconnect.entity.enums.*;
import com.alumniconnect.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final AlumniProfileRepository alumniProfileRepository;
    private final ConnectionRepository connectionRepository;
    private final MentorshipRequestRepository mentorshipRequestRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository eventRegistrationRepository;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final EngagementLogRepository engagementLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo-password}")
    private String demoPassword;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        ensureAdministrator();
        if (userRepository.count() > 1) {
            log.info("Database already contains data - demo seeding skipped.");
            return;
        }

        String encoded = passwordEncoder.encode(demoPassword);
        log.info("============================================================");
        log.info(" Seeding AlumniConnect demo data");
        log.info(" Demo password for all sample accounts: {}", demoPassword);
        log.info(" Admin login: {} / {}", adminEmail, adminPassword.isBlank() ? demoPassword : "(value of ADMIN_PASSWORD)");
        log.info("============================================================");

        User arjun = alumni("Arjun Mehta", "arjun.mehta@alumni.edu", "Computer Science", 2016,
                "Google", "Senior Software Engineer", 9,
                "Java, Spring Boot, System Design, Cloud, Microservices",
                "Backend engineer who loves building reliable systems at scale. Happy to help students break into product companies.",
                "Bengaluru, India", "https://linkedin.com/in/arjunmehta", "+91 98450 11223",
                "B.Tech Computer Science, University of Technology, 2012 - 2016",
                "Software Engineering, System Design, Career Guidance", true, VerificationStatus.VERIFIED, encoded);
        User priya = alumni("Priya Sharma", "priya.sharma@alumni.edu", "Computer Science", 2017,
                "Microsoft", "Product Manager", 8,
                "Product Strategy, Analytics, SQL, UX Research, Roadmapping",
                "Product manager focused on developer tools. I mentor students exploring product management and analytics roles.",
                "Hyderabad, India", "https://linkedin.com/in/priyasharma", "+91 98450 22334",
                "B.Tech Computer Science, University of Technology, 2013 - 2017",
                "Product Management, Analytics, Career Transitions", true, VerificationStatus.VERIFIED, encoded);
        User rohan = alumni("Rohan Iyer", "rohan.iyer@alumni.edu", "Computer Science", 2018,
                "Amazon", "Data Scientist", 7,
                "Python, Machine Learning, SQL, Statistics, Data Visualization",
                "Data scientist working on recommendation systems. I enjoy helping students build strong ML portfolios.",
                "Bengaluru, India", "https://linkedin.com/in/rohaniyer", "+91 98450 33445",
                "B.Tech Computer Science, University of Technology, 2014 - 2018",
                "Data Science, Machine Learning, Interview Preparation", true, VerificationStatus.VERIFIED, encoded);
        User sneha = alumni("Sneha Kulkarni", "sneha.kulkarni@alumni.edu", "Electronics & Communication", 2014,
                "Infosys", "Engineering Manager", 11,
                "Leadership, Embedded Systems, Agile, Mentoring, Delivery Management",
                "Engineering manager with a passion for building high-performing teams and supporting women in technology.",
                "Pune, India", "https://linkedin.com/in/snehakulkarni", "+91 98450 44556",
                "B.E. Electronics & Communication, University of Technology, 2010 - 2014",
                "Leadership, Engineering Management, Embedded Systems", true, VerificationStatus.VERIFIED, encoded);
        User vikram = alumni("Vikram Nair", "vikram.nair@alumni.edu", "Mechanical Engineering", 2012,
                "GreenGrid Energy", "Founder & CEO", 13,
                "Entrepreneurship, Renewable Energy, Business Development, Fundraising",
                "Founder building distributed solar infrastructure. Always excited to talk to students about clean energy and startups.",
                "Pune, India", "https://linkedin.com/in/vikramnair", "+91 98450 55667",
                "B.Tech Mechanical Engineering, University of Technology, 2008 - 2012",
                "Entrepreneurship, Clean Energy, Startup Strategy", true, VerificationStatus.VERIFIED, encoded);
        User meera = alumni("Meera Krishnan", "meera.krishnan@alumni.edu", "Design", 2019,
                "Zomato", "Design Lead", 6,
                "UI/UX, Figma, Design Systems, User Research, Prototyping",
                "Design lead crafting delightful consumer experiences. I love reviewing portfolios and mentoring young designers.",
                "Bengaluru, India", "https://linkedin.com/in/meerakrishnan", "+91 98450 66778",
                "B.Des Interaction Design, University of Technology, 2015 - 2019",
                "Product Design, UX Research, Portfolio Reviews", true, VerificationStatus.VERIFIED, encoded);
        User aditya = alumni("Aditya Rao", "aditya.rao@alumni.edu", "Civil Engineering", 2015,
                "Larsen & Toubro", "Senior Project Engineer", 10,
                "Project Management, AutoCAD, Structural Design, Site Execution",
                "Civil engineer delivering large infrastructure projects across South India.",
                "Chennai, India", "https://linkedin.com/in/adityarao", "+91 98450 77889",
                "B.Tech Civil Engineering, University of Technology, 2011 - 2015",
                "Project Management, Infrastructure Careers", false, VerificationStatus.PENDING, encoded);

        alumniExperience(arjun, "Google", "Senior Software Engineer", 2021, null, true,
                "Leading backend reliability for a large-scale consumer product.");
        alumniExperience(arjun, "Amazon", "Software Development Engineer II", 2018, 2021, false,
                "Built distributed services for marketplace order processing.");
        alumniExperience(priya, "Microsoft", "Product Manager", 2020, null, true,
                "Owns roadmap for developer productivity experiences.");
        alumniExperience(rohan, "Amazon", "Data Scientist", 2021, null, true,
                "Recommendation systems and experimentation platform.");
        alumniExperience(vikram, "GreenGrid Energy", "Founder & CEO", 2019, null, true,
                "Scaled a clean energy startup from 3 to 80 employees.");
        alumniExperience(meera, "Zomato", "Design Lead", 2022, null, true,
                "Leads a team of six designers for consumer ordering experiences.");
        alumniExperience(aditya, "Larsen & Toubro", "Senior Project Engineer", 2019, null, true,
                "Managing metro rail construction packages.");

        alumniEducation(arjun, "University of Technology", "B.Tech", "Computer Science", 2012, 2016);
        alumniEducation(priya, "University of Technology", "B.Tech", "Computer Science", 2013, 2017);
        alumniEducation(rohan, "University of Technology", "B.Tech", "Computer Science", 2014, 2018);
        alumniEducation(sneha, "University of Technology", "B.E.", "Electronics & Communication", 2010, 2014);
        alumniEducation(vikram, "University of Technology", "B.Tech", "Mechanical Engineering", 2008, 2012);
        alumniEducation(meera, "University of Technology", "B.Des", "Interaction Design", 2015, 2019);

        User aarav = student("Aarav Gupta", "aarav.gupta@student.edu", "Computer Science", 2026,
                "2022CS1042", "Java, Spring Boot, SQL, Data Structures, Git",
                "Final-year computer science student building full-stack web applications. Looking for backend engineering internships.",
                "Software Engineering, Backend Development", encoded);
        User diya = student("Diya Patel", "diya.patel@student.edu", "Computer Science", 2027,
                "2023CS1187", "Python, Machine Learning, SQL, Pandas, TensorFlow",
                "Third-year student fascinated by applied machine learning and data storytelling.",
                "Data Science, Machine Learning", encoded);
        User kabir = student("Kabir Singh", "kabir.singh@student.edu", "Electronics & Communication", 2026,
                "2022EC2091", "Embedded C, IoT, Python, Circuit Design",
                "Electronics student working on low-power IoT devices and firmware.",
                "Embedded Systems, IoT", encoded);
        User ananya = student("Ananya Reddy", "ananya.reddy@student.edu", "Design", 2027,
                "2023DS3021", "Figma, UI/UX, User Research, Prototyping",
                "Design student who enjoys solving everyday problems through thoughtful interfaces.",
                "Product Design, UX Research", encoded);
        User ishaan = student("Ishaan Verma", "ishaan.verma@student.edu", "Mechanical Engineering", 2026,
                "2022ME4055", "CAD, SolidWorks, Project Management, Thermodynamics",
                "Mechanical engineering student passionate about renewable energy systems.",
                "Renewable Energy, Product Management", encoded);

        studentProfileRepository.saveAll(List.of(
                aarav.getStudentProfile(), diya.getStudentProfile(), kabir.getStudentProfile(),
                ananya.getStudentProfile(), ishaan.getStudentProfile()));

        connection(aarav, arjun, ConnectionStatus.ACCEPTED);
        connection(aarav, priya, ConnectionStatus.ACCEPTED);
        connection(diya, rohan, ConnectionStatus.ACCEPTED);
        connection(ananya, meera, ConnectionStatus.ACCEPTED);
        connection(kabir, sneha, ConnectionStatus.PENDING);
        connection(ishaan, vikram, ConnectionStatus.PENDING);
        connection(aarav, meera, ConnectionStatus.PENDING);

        mentorship(aarav, arjun, RequestStatus.ACCEPTED,
                "Hi Arjun, I am preparing for backend internship interviews and would love guidance on system design fundamentals.");
        mentorship(diya, rohan, RequestStatus.PENDING,
                "Hello Rohan, I want to build a strong machine learning portfolio. Could you review my project ideas?");
        mentorship(ananya, meera, RequestStatus.ACCEPTED,
                "Hi Meera, I would love feedback on my design portfolio before internship applications open.");

        Post post1 = post(arjun, "Excited to be speaking at the Alumni Tech Summit next month! I will be sharing lessons from scaling backend systems at Google. If you are a student working on distributed systems, come say hello. 🚀",
                LocalDateTime.now().minusDays(1).minusHours(3));
        Post post2 = post(priya, "Product tip of the week: before writing a single line of a PRD, talk to five users. The best product insights rarely come from a conference room.\n\nStudents — what is the last product decision you changed after speaking to a real user?",
                LocalDateTime.now().minusDays(2));
        Post post3 = post(meera, "We are hiring design interns at Zomato! Bring curiosity, craft, and a portfolio that shows how you think — not just how it looks. Link in the opportunities section. 🎨",
                LocalDateTime.now().minusDays(3));
        Post post4 = post(diya, "Looking for advice: how did you structure your first data science portfolio project? I am deciding between a recommendation system and an NLP project for social impact.",
                LocalDateTime.now().minusDays(4));
        Post post5 = post(aditya, "Infrastructure is invisible until it fails. Three years on a metro project taught me more about stakeholder management than any course could.",
                LocalDateTime.now().minusDays(5));

        comment(post1, aarav, "This sounds amazing! Will the session be recorded for students who cannot attend in person?");
        comment(post1, arjun, "Yes Aarav — we will share the recording in the forum afterwards.");
        comment(post2, ananya, "I redesigned a campus food ordering flow after watching five students struggle with the checkout. Eye-opening!");
        comment(post4, rohan, "Start with the problem you care about, Diya. A small, well-evaluated project beats a flashy one. Happy to review it.");
        comment(post4, priya, "Also write down your assumptions and how you validated them — that is what interviewers ask about.");

        like(post1, aarav);
        like(post1, diya);
        like(post1, meera);
        like(post1, priya);
        like(post2, ananya);
        like(post2, aarav);
        like(post2, arjun);
        like(post4, rohan);
        like(post4, kabir);
        like(post5, ishaan);

        Job job1 = job(arjun, "Backend Engineer", "Google", "Bengaluru, India",
                "Design, build and operate reliable backend services that serve millions of users. You will work with Java, Spring Boot, gRPC and cloud infrastructure, and partner closely with product and SRE teams.",
                "B.Tech/B.E. in Computer Science or related field. 0-2 years of experience. Strong fundamentals in data structures, algorithms and distributed systems.",
                "Full-time", "₹18 - 24 LPA", 30);
        Job job2 = job(priya, "Associate Product Manager", "Microsoft", "Hyderabad, India",
                "Work with engineering and design to define product requirements, analyse usage data and ship features for developer productivity tools.",
                "Final-year students or recent graduates. Strong analytical and communication skills. Internship or project experience in product/analytics preferred.",
                "Full-time", "₹16 - 20 LPA", 25);
        Job job3 = job(rohan, "Data Science Intern", "Amazon", "Remote / Bengaluru",
                "Six-month internship on the recommendations team. Build evaluation pipelines, run experiments and present insights to senior scientists.",
                "Pre-final or final-year students in CS/IT/Statistics. Python, SQL and a basic understanding of ML algorithms required.",
                "Internship", "₹60,000 / month", 20);
        Job job4 = job(meera, "UI/UX Design Intern", "Zomato", "Remote",
                "Partner with senior designers on consumer ordering experiences. You will own small features end-to-end, from research to polished prototypes.",
                "Portfolio demonstrating interaction and visual design. Proficiency in Figma. Available for a 3-month internship.",
                "Internship", "₹40,000 / month", 15);
        Job job5 = job(vikram, "Graduate Engineer Trainee", "GreenGrid Energy", "Pune, India",
                "Rotational program across solar project design, site execution and business development. Ideal for engineers excited about clean energy.",
                "B.Tech/B.E. Mechanical or Electrical, graduating in 2026. Strong communication and willingness to travel to project sites.",
                "Full-time", "₹8 - 10 LPA", 40);

        application(job1, aarav, ApplicationStatus.APPLIED, "I have built two Spring Boot projects and would love to work on large-scale backend systems.");
        application(job3, aarav, ApplicationStatus.UNDER_REVIEW, "I have experience with Python and recommendation system coursework.");
        application(job3, diya, ApplicationStatus.APPLIED, "My ML project on campus food demand forecasting may be relevant to this role.");
        application(job4, ananya, ApplicationStatus.SHORTLISTED, "I have attached my portfolio and would love to work on consumer experiences.");

        User admin = userRepository.findByEmailIgnoreCase(adminEmail).orElseThrow();

        Event event1 = event("Alumni Tech Summit 2026", "A full-day conference bringing together alumni engineers, product leaders and students. Keynotes, panel discussions and hands-on workshops on AI, cloud and career growth.",
                LocalDateTime.now().plusDays(14).withHour(10).withMinute(0), LocalDateTime.now().plusDays(14).withHour(17).withMinute(0),
                "University Auditorium, Main Campus", "Conference", 300, admin);
        Event event2 = event("Career Mentorship Circle", "Small-group mentoring session for students preparing for internships. Bring your resume and one question you have always wanted to ask a product manager.",
                LocalDateTime.now().plusDays(7).withHour(18).withMinute(30), LocalDateTime.now().plusDays(7).withHour(20).withMinute(0),
                "Online (Microsoft Teams)", "Mentorship", 60, priya);
        Event event3 = event("Founders Fireside Chat", "Vikram Nair in conversation with the entrepreneurship cell about building a clean energy startup from campus to scale.",
                LocalDateTime.now().plusDays(21).withHour(16).withMinute(0), LocalDateTime.now().plusDays(21).withHour(17).withMinute(30),
                "Innovation Hub, Block C", "Talk", 120, vikram);
        Event event4 = event("Annual Alumni Reunion", "Reconnect with classmates, tour the new campus and celebrate outstanding alumni contributions. Family members welcome.",
                LocalDateTime.now().plusDays(45).withHour(11).withMinute(0), LocalDateTime.now().plusDays(45).withHour(18).withMinute(0),
                "Campus Lawns", "Reunion", 500, admin);

        eventRegistration(event1, aarav);
        eventRegistration(event1, diya);
        eventRegistration(event1, arjun);
        eventRegistration(event2, aarav);
        eventRegistration(event2, diya);
        eventRegistration(event2, ananya);
        eventRegistration(event3, ishaan);
        eventRegistration(event4, aarav);

        message(aarav, arjun, "Hi Arjun! Thank you for accepting my connection request. I really admire your work on distributed systems.", LocalDateTime.now().minusDays(2).minusHours(4));
        message(arjun, aarav, "Hey Aarav! Happy to connect. What are you working on these days?", LocalDateTime.now().minusDays(2).minusHours(3));
        message(aarav, arjun, "I am building a Spring Boot based event management app for our department. I am also preparing for backend interviews.", LocalDateTime.now().minusDays(2).minusHours(2));
        message(arjun, aarav, "That is a solid project. Focus on explaining trade-offs in your interviews. Send me your resume when it is ready.", LocalDateTime.now().minusDays(1).minusHours(6));
        message(diya, rohan, "Hi Rohan, thank you for connecting! I sent a mentorship request as well — would love your thoughts on my ML portfolio.", LocalDateTime.now().minusHours(20));
        message(rohan, diya, "Hi Diya, I saw it. Let us set up a 30-minute call this week — send me two project ideas beforehand.", LocalDateTime.now().minusHours(18));

        notification(aarav, "Arjun Mehta accepted your connection request.", NotificationType.CONNECTION, "/connections", true);
        notification(aarav, "Priya Sharma commented on a discussion you follow.", NotificationType.SYSTEM, "/forum", false);
        notification(aarav, "You are registered for Alumni Tech Summit 2026.", NotificationType.EVENT, "/events/1", false);
        notification(arjun, "Aarav Gupta sent you a message.", NotificationType.MESSAGE, "/messages", false);
        notification(arjun, "New application received for Backend Engineer.", NotificationType.JOB, "/jobs/1/applications", false);
        notification(priya, "New mentorship request from a student.", NotificationType.MENTORSHIP, "/mentorship", true);
        notification(diya, "Rohan Iyer replied to your message.", NotificationType.MESSAGE, "/messages", false);
        notification(admin, "New alumni registration pending verification.", NotificationType.SYSTEM, "/admin/users", false);

        log(aarav, "CONNECTION", "Aarav Gupta connected with Arjun Mehta");
        log(diya, "MENTORSHIP", "Diya Patel requested mentorship from Rohan Iyer");
        log(arjun, "JOB", "Arjun Mehta posted Backend Engineer at Google");
        log(ananya, "JOB_APPLICATION", "Ananya Reddy applied for UI/UX Design Intern at Zomato");
        log(priya, "EVENT", "Priya Sharma created Career Mentorship Circle");
        log(admin, "ADMIN", "Platform administrator verified alumni profiles");
        log(kabir, "PROFILE", "Kabir Singh updated their student profile");
        log(meera, "POST", "Meera Krishnan shared a discussion post");

        log.info("Demo data seeded: {} users, {} jobs, {} events, {} posts",
                userRepository.count(), jobRepository.count(), eventRepository.count(), postRepository.count());
    }

    private void ensureAdministrator() {
        if (userRepository.existsByEmailIgnoreCase(adminEmail)) {
            return;
        }
        String password = adminPassword == null || adminPassword.isBlank() ? demoPassword : adminPassword;
        User admin = User.builder()
                .fullName("Platform Administrator")
                .email(adminEmail.toLowerCase())
                .password(passwordEncoder.encode(password))
                .role(Role.ADMIN)
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        userRepository.save(admin);
        log.info("Initial administrator account created for {}", adminEmail);
        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("ADMIN_PASSWORD was not set - the administrator is using the demo password. Change it after first login.");
        }
    }

    private User alumni(String name, String email, String department, int year, String company, String title,
                        int experience, String skills, String bio, String location, String linkedin, String phone,
                        String education, String mentorshipAreas, boolean mentoring, VerificationStatus verification,
                        String encodedPassword) {
        User user = userRepository.save(User.builder()
                .fullName(name).email(email).password(encodedPassword).role(Role.ALUMNI)
                .accountStatus(AccountStatus.ACTIVE).build());
        AlumniProfile profile = AlumniProfile.builder()
                .user(user).department(department).graduationYear(year).currentCompany(company)
                .jobTitle(title).experienceYears(experience).skills(skills).bio(bio)
                .location(location).linkedinUrl(linkedin).phone(phone).education(education)
                .mentorshipAreas(mentorshipAreas).mentoringAvailable(mentoring)
                .verificationStatus(verification).build();
        alumniProfileRepository.save(profile);
        user.setAlumniProfile(profile);
        return user;
    }

    private User student(String name, String email, String department, int year, String enrollment,
                         String skills, String bio, String interests, String encodedPassword) {
        User user = userRepository.save(User.builder()
                .fullName(name).email(email).password(encodedPassword).role(Role.STUDENT)
                .accountStatus(AccountStatus.ACTIVE).build());
        StudentProfile profile = StudentProfile.builder()
                .user(user).department(department).graduationYear(year).enrollmentNumber(enrollment)
                .skills(skills).bio(bio).careerInterests(interests).location("Hyderabad, India")
                .education("B.Tech, University of Technology").build();
        studentProfileRepository.save(profile);
        user.setStudentProfile(profile);
        return user;
    }

    private void alumniExperience(User alumni, String company, String title, Integer start, Integer end,
                                  boolean current, String description) {
        AlumniProfile profile = alumniProfileRepository.findByUserId(alumni.getId()).orElseThrow();
        AlumniExperience experience = AlumniExperience.builder()
                .alumniProfile(profile).company(company).jobTitle(title).startYear(start)
                .endYear(end).current(current).description(description).build();
        profile.getExperiences().add(experience);
        alumniProfileRepository.save(profile);
    }

    private void alumniEducation(User alumni, String institution, String degree, String field,
                                 Integer start, Integer end) {
        AlumniProfile profile = alumniProfileRepository.findByUserId(alumni.getId()).orElseThrow();
        AlumniEducation education = AlumniEducation.builder()
                .alumniProfile(profile).institution(institution).degree(degree)
                .fieldOfStudy(field).startYear(start).endYear(end).build();
        profile.getEducations().add(education);
        alumniProfileRepository.save(profile);
    }

    private void connection(User sender, User receiver, ConnectionStatus status) {
        Connection connection = Connection.builder()
                .sender(sender).receiver(receiver).status(status).build();
        if (status == ConnectionStatus.ACCEPTED) {
            connection.setRespondedAt(LocalDateTime.now().minusDays(10));
        }
        connectionRepository.save(connection);
    }

    private void mentorship(User student, User alumni, RequestStatus status, String message) {
        MentorshipRequest request = MentorshipRequest.builder()
                .student(student).alumni(alumni).status(status).message(message).build();
        if (status != RequestStatus.PENDING) {
            request.setRespondedAt(LocalDateTime.now().minusDays(5));
        }
        mentorshipRequestRepository.save(request);
    }

    private Post post(User user, String content, LocalDateTime createdAt) {
        return postRepository.save(Post.builder().user(user).content(content).createdAt(createdAt).build());
    }

    private void comment(Post post, User user, String content) {
        commentRepository.save(Comment.builder().post(post).user(user).commentContent(content).build());
    }

    private void like(Post post, User user) {
        postLikeRepository.save(PostLike.builder().post(post).user(user).build());
    }

    private Job job(User alumni, String title, String company, String location, String description,
                    String eligibility, String type, String salary, int days) {
        return jobRepository.save(Job.builder()
                .alumni(alumni).jobTitle(title).company(company).location(location)
                .jobDescription(description).eligibility(eligibility).employmentType(type)
                .salaryRange(salary).applicationDeadline(LocalDate.now().plusDays(days))
                .active(true).build());
    }

    private void application(Job job, User student, ApplicationStatus status, String note) {
        jobApplicationRepository.save(JobApplication.builder()
                .job(job).student(student).resumePath("resumes/demo-resume-" + student.getId() + ".pdf")
                .resumeOriginalName(student.getFullName().replace(' ', '-') + "-Resume.pdf")
                .coverNote(note).applicationStatus(status).build());
    }

    private Event event(String title, String description, LocalDateTime start, LocalDateTime end,
                        String location, String category, int capacity, User creator) {
        return eventRepository.save(Event.builder()
                .title(title).description(description).eventDate(start).endDate(end)
                .location(location).category(category).capacity(capacity)
                .createdBy(creator).active(true).build());
    }

    private void eventRegistration(Event event, User user) {
        eventRegistrationRepository.save(EventRegistration.builder()
                .event(event).user(user).status(RegistrationStatus.REGISTERED).build());
    }

    private void message(User sender, User receiver, String content, LocalDateTime sentAt) {
        messageRepository.save(Message.builder()
                .sender(sender).receiver(receiver).messageContent(content)
                .sentAt(sentAt).readStatus(true).build());
    }

    private void notification(User user, String message, NotificationType type, String link, boolean read) {
        notificationRepository.save(Notification.builder()
                .user(user).notificationMessage(message).notificationType(type)
                .link(link).read(read).build());
    }

    private void log(User user, String type, String description) {
        engagementLogRepository.save(EngagementLog.builder()
                .user(user).activityType(type).activityDescription(description).build());
    }
}
