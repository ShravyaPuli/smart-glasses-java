package com.synapsear.service;

import com.synapsear.model.HealthData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import weka.classifiers.Classifier;
import weka.classifiers.trees.RandomForest;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.SerializationHelper;

import javax.annotation.PostConstruct;
import java.io.InputStream;
import java.util.ArrayList;

/**
 * Prediction Service
 * 
 * Handles machine learning predictions for health conditions.
 * Uses Weka ML library to replace Python scikit-learn functionality.
 * 
 * @author Shravya Puli
 */
@Service
public class PredictionService {
    
    private static final Logger logger = LoggerFactory.getLogger(PredictionService.class);
    
    private Classifier hypertensionModel;
    private Classifier cardiacModel;
    private Classifier anxietyModel;
    private Instances hypertensionDataset;
    private Instances cardiacDataset;
    private Instances anxietyDataset;
    
    @PostConstruct
    public void initialize() {
        try {
            initializeDatasets();
            loadModels();
            logger.info("Prediction Service initialized successfully");
        } catch (Exception e) {
            logger.error("Error initializing Prediction Service: ", e);
        }
    }

    /**
     * Initialize Weka datasets for predictions
     */
    private void initializeDatasets() {
        // Create hypertension dataset structure
        ArrayList<Attribute> hypertensionAttributes = new ArrayList<>();
        hypertensionAttributes.add(new Attribute("heartRate"));
        hypertensionAttributes.add(new Attribute("systolicBP"));
        hypertensionAttributes.add(new Attribute("diastolicBP"));
        hypertensionAttributes.add(new Attribute("age"));
        hypertensionAttributes.add(new Attribute("bmi"));
        
        ArrayList<String> hypertensionClass = new ArrayList<>();
        hypertensionClass.add("0");
        hypertensionClass.add("1");
        hypertensionAttributes.add(new Attribute("class", hypertensionClass));
        
        hypertensionDataset = new Instances("hypertension", hypertensionAttributes, 0);
        hypertensionDataset.setClassIndex(hypertensionDataset.numAttributes() - 1);
        
        // Create cardiac arrest dataset structure
        ArrayList<Attribute> cardiacAttributes = new ArrayList<>();
        cardiacAttributes.add(new Attribute("heartRate"));
        cardiacAttributes.add(new Attribute("spo2"));
        cardiacAttributes.add(new Attribute("systolicBP"));
        cardiacAttributes.add(new Attribute("diastolicBP"));
        cardiacAttributes.add(new Attribute("temperature"));
        
        ArrayList<String> cardiacClass = new ArrayList<>();
        cardiacClass.add("0");
        cardiacClass.add("1");
        cardiacAttributes.add(new Attribute("class", cardiacClass));
        
        cardiacDataset = new Instances("cardiac", cardiacAttributes, 0);
        cardiacDataset.setClassIndex(cardiacDataset.numAttributes() - 1);
        
        // Create anxiety dataset structure
        ArrayList<Attribute> anxietyAttributes = new ArrayList<>();
        anxietyAttributes.add(new Attribute("heartRate"));
        anxietyAttributes.add(new Attribute("spo2"));
        anxietyAttributes.add(new Attribute("temperature"));
        anxietyAttributes.add(new Attribute("restlessness"));
        anxietyAttributes.add(new Attribute("breathingRate"));
        
        ArrayList<String> anxietyClass = new ArrayList<>();
        anxietyClass.add("low");
        anxietyClass.add("moderate");
        anxietyClass.add("high");
        anxietyAttributes.add(new Attribute("class", anxietyClass));
        
        anxietyDataset = new Instances("anxiety", anxietyAttributes, 0);
        anxietyDataset.setClassIndex(anxietyDataset.numAttributes() - 1);
    }

    /**
     * Load or create ML models
     */
    private void loadModels() {
        try {
            // Try to load existing models, otherwise create new ones
            hypertensionModel = loadOrCreateModel("hypertension_model.model");
            cardiacModel = loadOrCreateModel("cardiac_model.model");
            anxietyModel = loadOrCreateModel("anxiety_model.model");
            
        } catch (Exception e) {
            logger.error("Error loading ML models: ", e);
            // Create default models if loading fails
            createDefaultModels();
        }
    }

    /**
     * Load model from file or create new one
     */
    private Classifier loadOrCreateModel(String filename) {
        try {
            // Try to load from resources
            InputStream modelStream = getClass().getClassLoader().getResourceAsStream("models/" + filename);
            if (modelStream != null) {
                return (Classifier) SerializationHelper.read(modelStream);
            }
        } catch (Exception e) {
            logger.warn("Could not load model {}: {}", filename, e.getMessage());
        }
        
        // Create new Random Forest model as default
        RandomForest rf = new RandomForest();
        rf.setNumIterations(100);
        rf.setMaxDepth(0); // Unlimited depth
        return rf;
    }

    /**
     * Create default models if loading fails
     */
    private void createDefaultModels() {
        hypertensionModel = new RandomForest();
        cardiacModel = new RandomForest();
        anxietyModel = new RandomForest();
        
        logger.info("Created default Random Forest models");
    }

    /**
     * Predict hypertension risk
     */
    public double predictHypertension(HealthData healthData) {
        try {
            Instance instance = createHypertensionInstance(healthData);
            
            // Use rule-based prediction if model is not trained
            if (!isModelTrained(hypertensionModel)) {
                return predictHypertensionRuleBased(healthData);
            }
            
            double[] distribution = hypertensionModel.distributionForInstance(instance);
            return distribution[1]; // Return probability of positive class
            
        } catch (Exception e) {
            logger.error("Error predicting hypertension: ", e);
            return predictHypertensionRuleBased(healthData);
        }
    }

    /**
     * Predict cardiac arrest risk
     */
    public double predictCardiacArrest(HealthData healthData) {
        try {
            Instance instance = createCardiacInstance(healthData);
            
            // Use rule-based prediction if model is not trained
            if (!isModelTrained(cardiacModel)) {
                return predictCardiacArrestRuleBased(healthData);
            }
            
            double[] distribution = cardiacModel.distributionForInstance(instance);
            return distribution[1]; // Return probability of positive class
            
        } catch (Exception e) {
            logger.error("Error predicting cardiac arrest: ", e);
            return predictCardiacArrestRuleBased(healthData);
        }
    }

    /**
     * Predict anxiety level
     */
    public double predictAnxiety(HealthData healthData) {
        try {
            Instance instance = createAnxietyInstance(healthData);
            
            // Use rule-based prediction if model is not trained
            if (!isModelTrained(anxietyModel)) {
                return predictAnxietyRuleBased(healthData);
            }
            
            double prediction = anxietyModel.classifyInstance(instance);
            return prediction / 2.0; // Convert to 0-1 scale (0=low, 0.5=moderate, 1=high)
            
        } catch (Exception e) {
            logger.error("Error predicting anxiety: ", e);
            return predictAnxietyRuleBased(healthData);
        }
    }

    /**
     * Create instance for hypertension prediction
     */
    private Instance createHypertensionInstance(HealthData healthData) {
        Instance instance = new DenseInstance(hypertensionDataset.numAttributes());
        instance.setDataset(hypertensionDataset);
        
        instance.setValue(0, healthData.getHeartRate());
        instance.setValue(1, healthData.getSystolicBP() > 0 ? healthData.getSystolicBP() : 120); // Default if not available
        instance.setValue(2, healthData.getDiastolicBP() > 0 ? healthData.getDiastolicBP() : 80); // Default if not available
        instance.setValue(3, 65); // Default age for elderly patients
        instance.setValue(4, 25); // Default BMI
        
        return instance;
    }

    /**
     * Create instance for cardiac arrest prediction
     */
    private Instance createCardiacInstance(HealthData healthData) {
        Instance instance = new DenseInstance(cardiacDataset.numAttributes());
        instance.setDataset(cardiacDataset);
        
        instance.setValue(0, healthData.getHeartRate());
        instance.setValue(1, healthData.getSpo2());
        instance.setValue(2, healthData.getSystolicBP() > 0 ? healthData.getSystolicBP() : 120);
        instance.setValue(3, healthData.getDiastolicBP() > 0 ? healthData.getDiastolicBP() : 80);
        instance.setValue(4, healthData.getTemperature());
        
        return instance;
    }

    /**
     * Create instance for anxiety prediction
     */
    private Instance createAnxietyInstance(HealthData healthData) {
        Instance instance = new DenseInstance(anxietyDataset.numAttributes());
        instance.setDataset(anxietyDataset);
        
        instance.setValue(0, healthData.getHeartRate());
        instance.setValue(1, healthData.getSpo2());
        instance.setValue(2, healthData.getTemperature());
        instance.setValue(3, calculateRestlessness(healthData)); // Derived measure
        instance.setValue(4, estimateBreathingRate(healthData)); // Estimated from heart rate
        
        return instance;
    }

    /**
     * Rule-based hypertension prediction
     */
    private double predictHypertensionRuleBased(HealthData healthData) {
        double risk = 0.0;
        
        // Heart rate factor
        if (healthData.getHeartRate() > 100) {
            risk += 0.3;
        } else if (healthData.getHeartRate() < 60) {
            risk += 0.2;
        }
        
        // Blood pressure factors (using defaults if not available)
        int systolic = healthData.getSystolicBP() > 0 ? healthData.getSystolicBP() : 120;
        int diastolic = healthData.getDiastolicBP() > 0 ? healthData.getDiastolicBP() : 80;
        
        if (systolic > 140 || diastolic > 90) {
            risk += 0.7; // High BP
        } else if (systolic > 130 || diastolic > 80) {
            risk += 0.4; // Elevated BP
        }
        
        return Math.min(risk, 1.0);
    }

    /**
     * Rule-based cardiac arrest prediction
     */
    private double predictCardiacArrestRuleBased(HealthData healthData) {
        double risk = 0.0;
        
        // Critical heart rate
        if (healthData.getHeartRate() < 40 || healthData.getHeartRate() > 150) {
            risk += 0.8;
        } else if (healthData.getHeartRate() < 50 || healthData.getHeartRate() > 120) {
            risk += 0.4;
        }
        
        // Critical SpO2
        if (healthData.getSpo2() < 85) {
            risk += 0.6;
        } else if (healthData.getSpo2() < 95) {
            risk += 0.3;
        }
        
        // Temperature factor
        if (healthData.getTemperature() > 39.0 || healthData.getTemperature() < 35.0) {
            risk += 0.3;
        }
        
        // Fall detection
        if (healthData.isFallDetected()) {
            risk += 0.5;
        }
        
        return Math.min(risk, 1.0);
    }

    /**
     * Rule-based anxiety prediction
     */
    private double predictAnxietyRuleBased(HealthData healthData) {
        double anxietyScore = 0.0;
        
        // Heart rate factor
        if (healthData.getHeartRate() > 100) {
            anxietyScore += 0.4;
        } else if (healthData.getHeartRate() > 90) {
            anxietyScore += 0.2;
        }
        
        // SpO2 factor (anxiety can affect breathing)
        if (healthData.getSpo2() < 96) {
            anxietyScore += 0.2;
        }
        
        // Temperature factor (stress response)
        if (healthData.getTemperature() > 37.5) {
            anxietyScore += 0.1;
        }
        
        return Math.min(anxietyScore, 1.0);
    }

    /**
     * Calculate restlessness indicator
     */
    private double calculateRestlessness(HealthData healthData) {
        // Derive from heart rate variability
        int hr = healthData.getHeartRate();
        if (hr > 90) return 3.0; // High restlessness
        if (hr > 80) return 2.0; // Moderate restlessness
        return 1.0; // Low restlessness
    }

    /**
     * Estimate breathing rate from heart rate
     */
    private double estimateBreathingRate(HealthData healthData) {
        // Rough estimation: normal breathing rate is 12-20 breaths per minute
        // Higher heart rate typically correlates with higher breathing rate
        int hr = healthData.getHeartRate();
        return Math.max(12, Math.min(30, hr * 0.2));
    }

    /**
     * Check if model has been trained
     */
    private boolean isModelTrained(Classifier model) {
        // For this implementation, we assume models are not pre-trained
        // In a real scenario, you would check if the model has been properly trained
        return false;
    }

    /**
     * Get prediction explanation
     */
    public String getHypertensionExplanation(HealthData healthData, double prediction) {
        if (prediction > 0.7) {
            return "High risk of hypertension based on elevated heart rate and blood pressure indicators.";
        } else if (prediction > 0.4) {
            return "Moderate risk of hypertension. Monitor blood pressure regularly.";
        } else {
            return "Low risk of hypertension. Vital signs appear normal.";
        }
    }

    /**
     * Get cardiac risk explanation
     */
    public String getCardiacRiskExplanation(HealthData healthData, double prediction) {
        if (prediction > 0.7) {
            return "High cardiac risk detected. Critical vital signs require immediate medical attention.";
        } else if (prediction > 0.4) {
            return "Elevated cardiac risk. Monitor closely and consult healthcare provider.";
        } else {
            return "Low cardiac risk. Vital signs within acceptable range.";
        }
    }

    /**
     * Get anxiety level explanation
     */
    public String getAnxietyExplanation(HealthData healthData, double prediction) {
        if (prediction > 0.7) {
            return "High anxiety level indicated by elevated heart rate and physiological stress markers.";
        } else if (prediction > 0.4) {
            return "Moderate anxiety level. Consider relaxation techniques and stress management.";
        } else {
            return "Low anxiety level. Physiological indicators suggest calm state.";
        }
    }
}