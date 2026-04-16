package com.postit.ui;

import com.postit.domain.Post;
import com.postit.service.PostService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.theme.lumo.LumoUtility;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Route("")
@AnonymousAllowed
@com.vaadin.flow.component.page.Push
public class MainView extends VerticalLayout {

    private static final DateTimeFormatter CLOCK_FORMATTER =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final PostService postService;

    private VerticalLayout postsContainer;
    private Span clockSpan;
    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> clockTask;

    @Autowired
    public MainView(PostService postService) {
        this.postService = postService;
        setSizeFull();
        setPadding(false);
        setSpacing(false);
        buildLayout();
    }

    private void buildLayout() {
        // Header
        Div header = new Div();
        header.addClassNames("post-it-header");
        header.getStyle()
            .set("background-color", "#1a1a2e")
            .set("padding", "16px")
            .set("text-align", "center")
            .set("width", "100%");
        H1 title = new H1("post-it");
        title.getStyle().set("color", "#e94560").set("margin", "0");
        header.add(title);

        // Posts container (scrollable body)
        postsContainer = new VerticalLayout();
        postsContainer.setId("posts-container");
        postsContainer.setPadding(true);
        postsContainer.setSpacing(true);
        postsContainer.getStyle()
            .set("overflow-y", "auto")
            .set("flex", "1")
            .set("width", "100%")
            .set("position", "relative");

        // Upload button (fixed bottom-right)
        MemoryBuffer buffer = new MemoryBuffer();
        com.vaadin.flow.component.button.Button uploadBtn =
            new com.vaadin.flow.component.button.Button("📷 Upload Photo");
        Upload upload = new Upload(buffer);
        upload.setUploadButton(uploadBtn);
        upload.setId("photo-upload");
        upload.setAcceptedFileTypes("image/jpeg", "image/png", "image/heic");
        upload.setMaxFiles(1);
        upload.setDropAllowed(false);
        upload.getStyle()
            .set("position", "fixed")
            .set("bottom", "24px")
            .set("right", "24px")
            .set("z-index", "1000");

        upload.addSucceededListener(event -> {
            try {
                byte[] imageBytes = buffer.getInputStream().readAllBytes();
                PostCard placeholder = new PostCard();
                UI ui = UI.getCurrent();
                ui.access(() -> postsContainer.addComponentAsFirst(placeholder));

                Runnable task = () -> {
                    try {
                        Post post = postService.createPost(imageBytes);
                        ui.access(() -> {
                            placeholder.setLoaded(post);
                        });
                    } catch (Exception e) {
                        ui.access(() -> {
                            postsContainer.remove(placeholder);
                            Notification.show("Failed to create post: " + e.getMessage(),
                                3000, Notification.Position.TOP_CENTER);
                        });
                    }
                };
                Thread.ofVirtual().start(task);
            } catch (IOException e) {
                Notification.show("Could not read uploaded file.", 3000,
                    Notification.Position.TOP_CENTER);
            }
        });

        upload.addFileRejectedListener(event ->
            Notification.show("Only photo files are accepted (JPEG, PNG, HEIC).",
                3000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR)
        );

        // Footer
        Div footer = new Div();
        footer.getStyle()
            .set("background-color", "#0f3460")
            .set("color", "#e0e0e0")
            .set("padding", "12px 24px")
            .set("text-align", "center")
            .set("width", "100%");
        clockSpan = new Span();
        clockSpan.setId("footer-clock");
        clockSpan.setText(LocalDateTime.now().format(CLOCK_FORMATTER));
        Span footerText = new Span("I tre i tre  —  ");
        footer.add(footerText, clockSpan);

        add(header, postsContainer, upload, footer);
        setFlexGrow(1, postsContainer);
    }

    @PostConstruct
    public void loadExistingPosts() {
        List<Post> posts = postService.getAllPostsDescending();
        for (Post post : posts) {
            PostCard card = new PostCard();
            card.setLoaded(post);
            postsContainer.add(card);
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        UI ui = attachEvent.getUI();
        scheduler = Executors.newSingleThreadScheduledExecutor();
        clockTask = scheduler.scheduleAtFixedRate(() ->
            ui.access(() -> clockSpan.setText(LocalDateTime.now().format(CLOCK_FORMATTER))),
            1, 1, TimeUnit.SECONDS
        );
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        super.onDetach(detachEvent);
        if (clockTask != null) clockTask.cancel(true);
        if (scheduler != null) scheduler.shutdownNow();
    }
}
