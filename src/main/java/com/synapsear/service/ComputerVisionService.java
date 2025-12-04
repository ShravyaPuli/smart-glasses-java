package com.synapsear.service;

import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import org.opencv.objdetect.CascadeClassifier;
import org.opencv.videoio.VideoCapture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Computer Vision Service
 * 
 * Handles OpenCV operations for gesture detection, face recognition,
 * and medicine recognition using computer vision techniques.
 * Equivalent to the integrated_ar.py functionality.
 * 
 * @author Shravya Puli
 */
@Service
public class ComputerVisionService {
    
    private static final Logger logger = LoggerFactory.getLogger(ComputerVisionService.class);
    
    static {
        // Load OpenCV native library
        try {
            nu.pattern.OpenCV.loadLocally();
            logger.info("OpenCV loaded successfully");
        } catch (Exception e) {
            logger.error("Failed to load OpenCV: ", e);
        }
    }
    
    private VideoCapture camera;
    private boolean isCameraActive = false;
    private ExecutorService executorService = Executors.newSingleThreadExecutor();
    private CascadeClassifier handCascade;
    
    // Gesture detection variables
    private boolean gestureDetectionActive = false;
    private GestureListener gestureListener;
    
    // Medicine detection
    private List<String> recognizedMedicines = new ArrayList<>();
    
    @PostConstruct
    public void initialize() {
        try {
            // Initialize camera
            camera = new VideoCapture(0);
            if (!camera.isOpened()) {
                logger.warn("Default camera not available, trying camera 1");
                camera = new VideoCapture(1);
            }
            
            logger.info("Computer Vision Service initialized");
        } catch (Exception e) {
            logger.error("Error initializing Computer Vision Service: ", e);
        }
    }

    /**
     * Start camera capture
     */
    public boolean startCamera() {
        try {
            if (camera == null) {
                camera = new VideoCapture(0);
            }
            
            if (!camera.isOpened()) {
                camera.open(0);
            }
            
            if (camera.isOpened()) {
                isCameraActive = true;
                logger.info("Camera started successfully");
                return true;
            } else {
                logger.error("Failed to start camera");
                return false;
            }
        } catch (Exception e) {
            logger.error("Error starting camera: ", e);
            return false;
        }
    }

    /**
     * Stop camera capture
     */
    public void stopCamera() {
        try {
            isCameraActive = false;
            if (camera != null && camera.isOpened()) {
                camera.release();
                logger.info("Camera stopped");
            }
        } catch (Exception e) {
            logger.error("Error stopping camera: ", e);
        }
    }

    /**
     * Capture current frame from camera
     */
    public Mat captureFrame() {
        if (!isCameraActive || camera == null || !camera.isOpened()) {
            return null;
        }
        
        try {
            Mat frame = new Mat();
            boolean success = camera.read(frame);
            
            if (success && !frame.empty()) {
                return frame;
            } else {
                logger.warn("Failed to capture frame or frame is empty");
                return null;
            }
        } catch (Exception e) {
            logger.error("Error capturing frame: ", e);
            return null;
        }
    }

    /**
     * Start gesture detection
     */
    public void startGestureDetection(GestureListener listener) {
        this.gestureListener = listener;
        this.gestureDetectionActive = true;
        
        CompletableFuture.runAsync(() -> {
            logger.info("Starting gesture detection");
            
            while (gestureDetectionActive && isCameraActive) {
                try {
                    Mat frame = captureFrame();
                    if (frame != null) {
                        detectGestures(frame);
                    }
                    Thread.sleep(100); // Process at ~10 FPS
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.error("Error in gesture detection: ", e);
                }
            }
            
            logger.info("Gesture detection stopped");
        }, executorService);
    }

    /**
     * Stop gesture detection
     */
    public void stopGestureDetection() {
        gestureDetectionActive = false;
        logger.info("Gesture detection stopping...");
    }

    /**
     * Detect gestures in frame
     */
    private void detectGestures(Mat frame) {
        try {
            // Convert to HSV for better hand detection
            Mat hsvFrame = new Mat();
            Imgproc.cvtColor(frame, hsvFrame, Imgproc.COLOR_BGR2HSV);
            
            // Define skin color range in HSV
            Scalar lowerSkin = new Scalar(0, 20, 70);
            Scalar upperSkin = new Scalar(20, 255, 255);
            
            // Create mask for skin color
            Mat skinMask = new Mat();
            Core.inRange(hsvFrame, lowerSkin, upperSkin, skinMask);
            
            // Apply morphological operations to clean up mask
            Mat kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, new Size(11, 11));
            Imgproc.morphologyEx(skinMask, skinMask, Imgproc.MORPH_CLOSE, kernel);
            Imgproc.medianBlur(skinMask, skinMask, 19);
            
            // Find contours
            List<MatOfPoint> contours = new ArrayList<>();
            Mat hierarchy = new Mat();
            Imgproc.findContours(skinMask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE);
            
            // Process largest contour (likely the hand)
            if (!contours.isEmpty()) {
                double maxArea = 0;
                MatOfPoint largestContour = null;
                
                for (MatOfPoint contour : contours) {
                    double area = Imgproc.contourArea(contour);
                    if (area > maxArea && area > 5000) { // Minimum area threshold
                        maxArea = area;
                        largestContour = contour;
                    }
                }
                
                if (largestContour != null) {
                    analyzeHandGesture(largestContour, frame);
                }
            }
            
        } catch (Exception e) {
            logger.error("Error detecting gestures: ", e);
        }
    }

    /**
     * Analyze hand gesture from contour
     */
    private void analyzeHandGesture(MatOfPoint contour, Mat frame) {
        try {
            // Find convex hull
            MatOfInt hullIndices = new MatOfInt();
            Imgproc.convexHull(contour, hullIndices);
            
            // Convert hull indices to points
            Point[] contourPoints = contour.toArray();
            int[] hullIndicesArray = hullIndices.toArray();
            Point[] hullPoints = new Point[hullIndicesArray.length];
            
            for (int i = 0; i < hullIndicesArray.length; i++) {
                hullPoints[i] = contourPoints[hullIndicesArray[i]];
            }
            
            MatOfPoint hullContour = new MatOfPoint(hullPoints);
            
            // Find convexity defects
            MatOfInt4 defects = new MatOfInt4();
            Imgproc.convexityDefects(contour, hullIndices, defects);
            
            // Count fingers based on defects
            int fingerCount = countFingers(contour, hullContour, defects, frame);
            
            // Trigger gesture based on finger count
            if (gestureListener != null) {
                GestureType gesture = mapFingerCountToGesture(fingerCount);
                if (gesture != null) {
                    gestureListener.onGestureDetected(gesture, fingerCount);
                }
            }
            
        } catch (Exception e) {
            logger.error("Error analyzing hand gesture: ", e);
        }
    }

    /**
     * Count fingers based on convexity defects
     */
    private int countFingers(MatOfPoint contour, MatOfPoint hull, MatOfInt4 defects, Mat frame) {
        int fingerCount = 0;
        
        if (defects.rows() > 0) {
            int[] defectsArray = defects.toArray();
            Point[] contourPoints = contour.toArray();
            
            for (int i = 0; i < defectsArray.length; i += 4) {
                int startIdx = defectsArray[i];
                int endIdx = defectsArray[i + 1];
                int farIdx = defectsArray[i + 2];
                int depth = defectsArray[i + 3];
                
                if (depth > 10000) { // Depth threshold for significant defects
                    Point start = contourPoints[startIdx];
                    Point end = contourPoints[endIdx];
                    Point far = contourPoints[farIdx];
                    
                    // Calculate angle at the defect point
                    double angle = calculateAngle(start, far, end);
                    
                    if (angle < Math.PI / 2) { // 90 degrees
                        fingerCount++;
                    }
                }
            }
        }
        
        // Add one more finger (since defects count gaps between fingers)
        if (fingerCount > 0) {
            fingerCount++;
        }
        
        return Math.min(fingerCount, 5); // Maximum 5 fingers
    }

    /**
     * Calculate angle between three points
     */
    private double calculateAngle(Point p1, Point p2, Point p3) {
        double angle1 = Math.atan2(p1.y - p2.y, p1.x - p2.x);
        double angle2 = Math.atan2(p3.y - p2.y, p3.x - p2.x);
        double angle = Math.abs(angle1 - angle2);
        
        if (angle > Math.PI) {
            angle = 2 * Math.PI - angle;
        }
        
        return angle;
    }

    /**
     * Map finger count to gesture type
     */
    private GestureType mapFingerCountToGesture(int fingerCount) {
        switch (fingerCount) {
            case 1:
                return GestureType.ONE_FINGER;
            case 2:
                return GestureType.TWO_FINGERS;
            case 3:
                return GestureType.THREE_FINGERS;
            case 4:
                return GestureType.FOUR_FINGERS;
            case 5:
                return GestureType.OPEN_HAND;
            case 0:
                return GestureType.CLOSED_FIST;
            default:
                return null;
        }
    }

    /**
     * Detect medicine in current frame (placeholder for AI integration)
     */
    public String detectMedicine() {
        Mat frame = captureFrame();
        if (frame == null) {
            return null;
        }
        
        // This would integrate with Google Gemini AI or other vision APIs
        // For now, return a placeholder
        return analyzeMedicineImage(frame);
    }

    /**
     * Analyze medicine from image (placeholder for AI integration)
     */
    private String analyzeMedicineImage(Mat frame) {
        // In the Python version, this uses Google Gemini AI
        // This would need to be implemented using Java HTTP clients
        // to call the Google Gemini API or other vision services
        
        logger.debug("Medicine detection would be implemented here");
        return "Medicine detection requires AI API integration";
    }

    /**
     * Check if camera is active
     */
    public boolean isCameraActive() {
        return isCameraActive;
    }

    /**
     * Get list of recognized medicines
     */
    public List<String> getRecognizedMedicines() {
        return new ArrayList<>(recognizedMedicines);
    }

    /**
     * Gesture detection interface
     */
    public interface GestureListener {
        void onGestureDetected(GestureType gesture, int fingerCount);
    }

    /**
     * Gesture types
     */
    public enum GestureType {
        CLOSED_FIST,
        ONE_FINGER,
        TWO_FINGERS,
        THREE_FINGERS,
        FOUR_FINGERS,
        OPEN_HAND,
        PINCH,
        SWIPE_LEFT,
        SWIPE_RIGHT
    }
}