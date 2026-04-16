package com.postit.service;

import com.postit.domain.JokeTemplate;
import com.postit.domain.Post;
import com.postit.repository.JokeTemplateRepository;
import com.postit.repository.PostRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PostServiceImpl implements PostService {

    private static final int MAX_WIDTH = 1200;
    private static final float JPEG_QUALITY = 0.8f;
    private static final String FALLBACK_PLACE = "this mysterious location";

    private final ExifService exifService;
    private final GeocodingService geocodingService;
    private final JokeTemplateRepository jokeTemplateRepository;
    private final PostRepository postRepository;

    @Autowired
    public PostServiceImpl(ExifService exifService,
                           GeocodingService geocodingService,
                           JokeTemplateRepository jokeTemplateRepository,
                           PostRepository postRepository) {
        this.exifService = exifService;
        this.geocodingService = geocodingService;
        this.jokeTemplateRepository = jokeTemplateRepository;
        this.postRepository = postRepository;
    }

    @Override
    @Transactional
    public Post createPost(byte[] imageBytes) {
        // 1. Extract GPS
        Optional<double[]> gpsOpt = exifService.extractGpsCoordinates(imageBytes);

        // 2. Resolve place name
        Double latitude = null;
        Double longitude = null;
        String location = null;
        String placeName = FALLBACK_PLACE;

        if (gpsOpt.isPresent()) {
            latitude = gpsOpt.get()[0];
            longitude = gpsOpt.get()[1];
            location = geocodingService.resolvePlaceName(latitude, longitude);
            placeName = location;
        }

        // 3. Select random joke template
        JokeTemplate template = jokeTemplateRepository.findRandom();
        String joke = template != null
            ? template.getTemplate().replace("{place}", placeName)
            : "You visited " + placeName + ".";

        // 4. Resize image
        byte[] resizedPhoto = resizeImage(imageBytes);

        // 5. Persist
        Post post = new Post(resizedPhoto, location, latitude, longitude, joke, LocalDateTime.now());
        return postRepository.save(post);
    }

    @Override
    public List<Post> getAllPostsDescending() {
        return postRepository.findAllByOrderByCreatedAtDesc();
    }

    private byte[] resizeImage(byte[] imageBytes) {
        try {
            BufferedImage original = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (original == null) {
                return imageBytes;
            }
            int origWidth = original.getWidth();
            if (origWidth <= MAX_WIDTH) {
                return compressJpeg(original);
            }
            int newHeight = (int) ((double) original.getHeight() * MAX_WIDTH / origWidth);
            BufferedImage resized = new BufferedImage(MAX_WIDTH, newHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = resized.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(original, 0, 0, MAX_WIDTH, newHeight, null);
            g.dispose();
            return compressJpeg(resized);
        } catch (Exception e) {
            return imageBytes;
        }
    }

    private byte[] compressJpeg(BufferedImage image) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam params = writer.getDefaultWriteParam();
        params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        params.setCompressionQuality(JPEG_QUALITY);
        writer.setOutput(new MemoryCacheImageOutputStream(out));
        writer.write(null, new IIOImage(image, null, null), params);
        writer.dispose();
        return out.toByteArray();
    }
}
