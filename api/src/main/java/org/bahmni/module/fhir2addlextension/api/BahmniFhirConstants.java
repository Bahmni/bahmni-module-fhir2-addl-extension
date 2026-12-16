package org.bahmni.module.fhir2addlextension.api;

import org.hl7.fhir.r4.model.ResourceType;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class BahmniFhirConstants {

    private BahmniFhirConstants() {
	}
	
	public static final String FHIR_NAMESPACE = "http://fhir.bahmni.org";
	public static final String EXTENSION_PREFIX = FHIR_NAMESPACE + "/ext";

	public static final String BAHMNI_CODE_SYSTEM_PREFIX = FHIR_NAMESPACE + "/code-system";
	
	public static final String ORDER_TYPE_SYSTEM_URI = BAHMNI_CODE_SYSTEM_PREFIX + "/order-type";

	public static final String ORDER_TYPE_CATEGORY_SYSTEM_URI = BAHMNI_CODE_SYSTEM_PREFIX + "/order-type-category";
	
	public static final String SP_NUMBER_OF_VISITS = "numberOfVisits";
	
	public static final String LAB_TEST_CONCEPT_CLASS = "LabTest";
	
	public static final String TEST_CONCEPT_CLASS = "Test";
	
	public static final String LABSET_CONCEPT_CLASS = "LabSet";
	
	public static final String LAB_ORDER_CONCEPT_TYPE_EXTENSION_URL = EXTENSION_PREFIX + "/lab-order-concept-type";
	public static final String VALUESET_CONCEPT_CLASS_EXTENSION_URL = EXTENSION_PREFIX + "/ValueSet/concept-class";

	public static final Set<ResourceType> ENCOUNTER_BUNDLE_SUPPORTED_RESOURCES = Collections.unmodifiableSet(
			new HashSet<>(Arrays.asList(
					ResourceType.Encounter,
					ResourceType.AllergyIntolerance,
					ResourceType.Condition,
					ResourceType.ServiceRequest,
					ResourceType.MedicationRequest,
					ResourceType.Observation,
					ResourceType.Immunization,
					ResourceType.DocumentReference
			))
	);

	public static final String FHIR_EXT_EPISODE_OF_CARE_REASON = EXTENSION_PREFIX + "/episode-of-care/reason";
	public static final String FHIR_EXT_PATIENT_IDENTIFIER_PROGRAM_REFERENCE = EXTENSION_PREFIX + "/patient/identifier#program-reference";
	public static final String FHIR_EXT_EPISODE_OF_CARE_PROGRAM_REFERENCE = EXTENSION_PREFIX + "/episode-of-care/program-reference";
	public static final String INCLUDE_EPISODE_OF_CARE_PARAM = "episode-of-care";
	public static final String EPISODE_OF_CARE_REFERENCE_SEARCH_PARAM = "episodeOfCare.reference.search.handler";
	public static final String FHIR_EXT_DOCUMENT_REFERENCE_ATTRIBUTE = EXTENSION_PREFIX + "/document-reference/attribute";
	public static final String FHIR_EXT_DOCUMENT_REFERENCE_BASED_ON = EXTENSION_PREFIX + "/document-reference/based-on-service-request";
	public static final String FHIR_EXT_PATIENT_ATTRIBUTE_PREFIX = EXTENSION_PREFIX + "/patient/";
	public static final String FHIR_EXT_PATIENT_DATE_CREATED = EXTENSION_PREFIX + "/patient-record/date-created";
	public static final String FHIR_EXT_SERVICE_REQUEST_ATTRIBUTE_PREFIX = EXTENSION_PREFIX + "/service-request/";
	public static final String FHIR_EXT_MEDICATION_REQUEST_DATE_STOPPED = EXTENSION_PREFIX + "/medicationRequest/dateStopped";
	public static final String FHIR_EXT_MEDICATION_REQUEST_NOTE_CATEGORY = EXTENSION_PREFIX + "/medicationRequest/note-category";
	public static final String FHIR_EXT_MEDICATION_REQUEST_FULFILMENT_ACTIONS = EXTENSION_PREFIX + "/medicationRequest/fulfilment-actions";
	public static final String FULFILMENT_ACTION_ORDER_ATTRIBUTE_TYPE_NAME = "FULFILMENT_ACTION";
	public static final String FHIR_EXT_IMAGING_STUDY_PERFORMER = EXTENSION_PREFIX + "/imaging-study/performer";
	public static final String FHIR_EXT_IMAGING_STUDY_COMPLETION_DATE = EXTENSION_PREFIX + "/imaging-study/completion-date";
	public static final String FHIR_EXT_IMAGING_STUDY_QUALITY_OBSERVATION = EXTENSION_PREFIX + "/imaging-study/quality-observation";
	public static final String FHIR_EXT_OBSERVATION_FORM_NAMESPACE_PATH = EXTENSION_PREFIX + "/observation/form-namespace-path";
	public static final String FHIR_EXT_OBSERVATION_ATTACHMENT_VALUE = EXTENSION_PREFIX + "/observation/obs-value-attachment";
	public static final String INCLUDE_BASED_ON_PARAM = "basedon";
	public static final String IMAGING_STUDY = "ImagingStudy";
	public static final String APPOINTMENT = "Appointment";

	// Appointment System URIs
	public static final String BAHMNI_APPOINTMENT_SYSTEM = BAHMNI_CODE_SYSTEM_PREFIX + "/appointments";
	public static final String BAHMNI_APPOINTMENT_SERVICE_SYSTEM = BAHMNI_CODE_SYSTEM_PREFIX + "/appointment-services";

	// Patient Photo
	public static final String PATIENT_PHOTO_CONTENT_TYPE = "image/jpeg";
	public static final String PATIENT_PHOTO_URL_TEMPLATE = "/openmrs/ws/rest/v2/patientImage?patientUuid=%s";

	public static final String FHIR_EXT_SERVICE_REQUEST_UPDATED_BY = EXTENSION_PREFIX + "/service-request/updated-by";
	public static final String FHIR_EXT_SERVICE_REQUEST_UPDATED_ON = EXTENSION_PREFIX + "/service-request/updated-on";
	public static final String FHIR_EXT_SERVICE_REQUEST_ORDER_SHORT_NAME = EXTENSION_PREFIX + "/service-request/order-short-name";

	public static final String NAME_SEARCH_HANDLER = "task.name.search.handler";
	public static final String SP_TASK_NAME = "name";
	public static final String FHIR_EXT_TASK_NAME = EXTENSION_PREFIX + "/task/name";

	public static final String SP_ORDER_LOCATION = "location";
	public static final String ORDER_LOCATION_SEARCH_HANDLER = "order.location.search.handler";

	public static final String SP_VISIT = "visit";
	public static final String VISIT_REFERENCE_SEARCH_HANDLER = "medication.request.visit.search.handler";

	public static final String FHIR_EXT_MEDICATION_REQUEST_ADMISSION_STATUS = EXTENSION_PREFIX
	        + "/medication-request/admission-status";

	public static final String ADMISSION_STATUS_VISIT_ATTRIBUTE_TYPE_NAME = "Admission Status";
}
