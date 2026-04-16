package com.postit.service;

import org.apache.commons.imaging.Imaging;
import org.apache.commons.imaging.common.ImageMetadata;
import org.apache.commons.imaging.formats.jpeg.JpegImageMetadata;
import org.apache.commons.imaging.formats.tiff.TiffField;
import org.apache.commons.imaging.formats.tiff.constants.GpsTagConstants;
import org.apache.commons.imaging.formats.tiff.taginfos.TagInfo;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ExifServiceImpl implements ExifService {

    @Override
    public Optional<double[]> extractGpsCoordinates(byte[] imageBytes) {
        try {
            ImageMetadata metadata = Imaging.getMetadata(imageBytes);
            if (!(metadata instanceof JpegImageMetadata jpegMetadata)) {
                return Optional.empty();
            }

            double[] latDms = getRationalValues(jpegMetadata, GpsTagConstants.GPS_TAG_GPS_LATITUDE);
            String latRef = getStringValue(jpegMetadata, GpsTagConstants.GPS_TAG_GPS_LATITUDE_REF);
            double[] lonDms = getRationalValues(jpegMetadata, GpsTagConstants.GPS_TAG_GPS_LONGITUDE);
            String lonRef = getStringValue(jpegMetadata, GpsTagConstants.GPS_TAG_GPS_LONGITUDE_REF);

            if (latDms == null || lonDms == null || latRef == null || lonRef == null) {
                return Optional.empty();
            }

            double lat = dmsToDecimal(latDms[0], latDms[1], latDms[2]);
            double lon = dmsToDecimal(lonDms[0], lonDms[1], lonDms[2]);

            if ("S".equalsIgnoreCase(latRef.trim())) lat = -lat;
            if ("W".equalsIgnoreCase(lonRef.trim())) lon = -lon;

            return Optional.of(new double[]{lat, lon});
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private double[] getRationalValues(JpegImageMetadata metadata, TagInfo tag) {
        try {
            TiffField field = metadata.findExifValueWithExactMatch(tag);
            if (field == null) return null;
            Object value = field.getValue();
            if (value instanceof double[] dArr) return dArr;
            if (value instanceof Number[] numArr) {
                double[] result = new double[numArr.length];
                for (int i = 0; i < numArr.length; i++) result[i] = numArr[i].doubleValue();
                return result;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private String getStringValue(JpegImageMetadata metadata, TagInfo tag) {
        try {
            TiffField field = metadata.findExifValueWithExactMatch(tag);
            if (field == null) return null;
            String val = field.getStringValue();
            return val != null ? val.trim() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private double dmsToDecimal(double degrees, double minutes, double seconds) {
        return degrees + (minutes / 60.0) + (seconds / 3600.0);
    }
}
