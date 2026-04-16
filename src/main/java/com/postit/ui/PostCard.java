package com.postit.ui;

import com.postit.domain.Post;
import com.vaadin.flow.component.dependency.JavaScript;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.server.StreamResource;

import java.io.ByteArrayInputStream;

@JavaScript("https://unpkg.com/leaflet@1.9.4/dist/leaflet.js")
@com.vaadin.flow.component.dependency.CssImport("https://unpkg.com/leaflet@1.9.4/dist/leaflet.css")
public class PostCard extends Div {

    private static final String CARD_STYLE =
        "width:100%;border-radius:8px;box-shadow:0 2px 8px rgba(0,0,0,0.15);" +
        "background:#ffffff;overflow:hidden;margin-bottom:16px";

    private static int mapIdCounter = 0;

    public PostCard() {
        getStyle().set("cssText", CARD_STYLE);
        showLoading();
    }

    private void showLoading() {
        removeAll();
        ProgressBar spinner = new ProgressBar();
        spinner.setIndeterminate(true);
        spinner.getStyle().set("width", "100%").set("margin", "24px 0");
        add(spinner);
    }

    public void setLoaded(Post post) {
        removeAll();

        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setSpacing(false);
        row.setPadding(false);
        row.getStyle().set("min-height", "300px");

        // === Photo section ===
        Div photoSection = new Div();
        photoSection.getStyle()
            .set("flex", "1")
            .set("display", "flex")
            .set("align-items", "center")
            .set("justify-content", "center")
            .set("background", "#f5f5f5")
            .set("overflow", "hidden");

        if (post.getPhoto() != null && post.getPhoto().length > 0) {
            try {
                StreamResource resource = new StreamResource(
                    "photo-" + post.getId() + ".jpg",
                    () -> new ByteArrayInputStream(post.getPhoto())
                );
                Image img = new Image(resource, "Uploaded photo");
                img.getStyle()
                    .set("width", "100%")
                    .set("height", "100%")
                    .set("object-fit", "cover");
                photoSection.add(img);
            } catch (Exception ignored) {
                // Component not attached to a Vaadin UI (e.g. in unit tests)
            }
        }

        // === Map section ===
        Div mapSection = new Div();
        mapSection.getStyle()
            .set("flex", "1")
            .set("min-height", "300px")
            .set("background", "#e8e8e8")
            .set("display", "flex")
            .set("align-items", "center")
            .set("justify-content", "center");

        if (post.getLatitude() != null && post.getLongitude() != null) {
            String mapId = "map-" + (++mapIdCounter);
            Div mapDiv = new Div();
            mapDiv.setId(mapId);
            mapDiv.getStyle().set("width", "100%").set("height", "300px");
            mapSection.add(mapDiv);

            double lat = post.getLatitude();
            double lon = post.getLongitude();
            String js = String.format("""
                setTimeout(function() {
                  var map = L.map('%s').setView([%f, %f], 13);
                  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    attribution: '© OpenStreetMap contributors'
                  }).addTo(map);
                  L.marker([%f, %f]).addTo(map);
                }, 200);
                """, mapId, lat, lon, lat, lon);
            if (isAttached()) {
                getElement().executeJs(js);
            }
        } else {
            Span notice = new Span("📍 Location unavailable");
            notice.setId("location-unavailable");
            notice.getStyle()
                .set("color", "#888")
                .set("font-style", "italic")
                .set("padding", "16px");
            mapSection.add(notice);
        }

        // === Joke section ===
        Div jokeSection = new Div();
        jokeSection.getStyle()
            .set("flex", "1")
            .set("display", "flex")
            .set("align-items", "center")
            .set("justify-content", "center")
            .set("padding", "24px")
            .set("background", "#fafafa");

        Span jokeText = new Span(post.getJoke() != null ? post.getJoke() : "");
        jokeText.setId("joke-text");
        jokeText.getStyle()
            .set("font-size", "1.1em")
            .set("font-style", "italic")
            .set("color", "#333")
            .set("line-height", "1.6")
            .set("text-align", "center");
        jokeSection.add(jokeText);

        row.add(photoSection, mapSection, jokeSection);
        add(row);
    }
}
