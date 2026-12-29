package org.bahmni.module.fhir2addlextension.api.translator.impl;

import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.bahmni.module.fhir2addlextension.api.context.AppContext;
import org.bahmni.module.fhir2addlextension.api.dao.OrderAttributeTypeDao;
import org.bahmni.module.fhir2addlextension.api.service.DispositionOrderTypeResolver;
import org.bahmni.module.fhir2addlextension.api.service.impl.ServiceRequestLocationReferenceResolverImpl;
import org.bahmni.module.fhir2addlextension.api.translator.OrderTypeTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.ServiceRequestExtensionTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.ServiceRequestPriorityTranslator;
import org.bahmni.module.fhir2addlextension.api.validators.ServiceRequestValidator;
import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.hl7.fhir.r4.model.StringType;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.openmrs.CareSetting;
import org.openmrs.Concept;
import org.openmrs.ConceptClass;
import org.openmrs.ConceptName;
import org.openmrs.DrugOrder;
import org.openmrs.Encounter;
import org.openmrs.Order;
import org.openmrs.OrderAttribute;
import org.openmrs.OrderAttributeType;
import org.openmrs.OrderType;
import org.openmrs.Patient;
import org.openmrs.Provider;
import org.openmrs.User;
import org.openmrs.api.AdministrationService;
import org.openmrs.api.OrderService;
import org.openmrs.api.context.Context;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.translators.ConceptTranslator;
import org.openmrs.module.fhir2.api.translators.EncounterReferenceTranslator;
import org.openmrs.module.fhir2.api.translators.LocationReferenceTranslator;
import org.openmrs.module.fhir2.api.translators.PatientReferenceTranslator;
import org.openmrs.module.fhir2.api.translators.PractitionerReferenceTranslator;
import org.openmrs.module.fhir2.api.translators.impl.OrderIdentifierTranslatorImpl;
import org.openmrs.order.OrderUtilTest;
import org.bahmni.module.fhir2addlextension.api.translator.BahmniOrderReferenceTranslator;
import org.mockito.MockedStatic;
import org.mockito.junit.MockitoJUnitRunner;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.bahmni.module.fhir2addlextension.api.TestDataFactory.exampleOrderAttrTypeIsBillingExempt;
import static org.bahmni.module.fhir2addlextension.api.TestDataFactory.exampleOrderAttrTypePriority;
import static org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants.ORDER_TYPE_SYSTEM_URI;
import static org.bahmni.module.fhir2addlextension.api.TestUtils.minusDays;
import static org.bahmni.module.fhir2addlextension.api.TestUtils.plusDays;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mockStatic;

@RunWith(MockitoJUnitRunner.class)
public class BahmniServiceRequestTranslatorImplTest {
	
	public static final String ORDER_TYPE_UUID = "52a447d3-a64a-11e3-9aeb-50e549534c5e";
	
	public static final String ORDER_TYPE_NAME = "Lab Order";
	
	private static final String SERVICE_REQUEST_UUID = "4e4851c3-c265-400e-acc9-1f1b0ac7f9c4";
	
	private static final String DISCONTINUED_ORDER_UUID = "efca4077-493c-496b-8312-856ee5d1cc27";
	
	private static final String ORDER_NUMBER = "ORD-1";
	
	private static final String DISCONTINUED_ORDER_NUMBER = "ORD-2";
	
	private static final String PRIOR_SERVICE_REQUEST_REFERENCE = FhirConstants.SERVICE_REQUEST + "/" + SERVICE_REQUEST_UUID;
	
	private static final String LOINC_SYSTEM_URL = "http://loinc.org";
	
	private static final String LOINC_CODE = "1000-1";
	
	private static final String PATIENT_UUID = "14d4f066-15f5-102d-96e4-000c29c2a5d7";
	
	private static final String ENCOUNTER_UUID = "y403fafb-e5e4-42d0-9d11-4f52e89d123r";
	
	private static final String PRACTITIONER_UUID = "b156e76e-b87a-4458-964c-a48e64a20fbb";
	
	private BahmniServiceRequestTranslatorImpl translator;
	
	@Mock
	private ConceptTranslator conceptTranslator;
	
	@Mock
	private PatientReferenceTranslator patientReferenceTranslator;
	
	@Mock
	private EncounterReferenceTranslator<Encounter> encounterReferenceTranslator;
	
	@Mock
	private PractitionerReferenceTranslator<Provider> practitionerReferenceTranslator;
	
	@Mock
	private OrderTypeTranslator orderTypeTranslator;
	
	@Mock
	private ServiceRequestPriorityTranslator serviceRequestPriorityTranslator;
	
	@Mock
	private ServiceRequestValidator serviceRequestValidator;
	
	@Mock
	private OrderService orderService;
	
	@Mock
	private OrderAttributeTypeDao orderAttributeTypeDao;
	
	@Mock
	private OrderAttributeTypeDao mockAttributeTypeDao;
	
	@Mock
	LocationReferenceTranslator locationReferenceTranslator;
	
	@Mock
	AppContext appContext;
	
	@Mock
	BahmniOrderReferenceTranslator bahmniOrderReferenceTranslator;
	
	private ServiceRequestExtensionTranslator extensionTranslator;
	
	@Mock
	private PractitionerReferenceTranslator<User> userPractitionerReferenceTranslator;
	
	@Mock
	private DispositionOrderTypeResolver dispositionOrderTypeResolver;
	
	@Mock
	private AdministrationService administrationService;
	
	private Order discontinuedOrder;
	
	private Order order;
	
	private Concept orderConcept;
	
	private ServiceRequest serviceRequest;
	
	private Concept testConcept;
	
	private Patient testPatient;
	
	private Encounter testEncounter;
	
	private Provider testProvider;
	
	private CareSetting testCareSetting;
	
	private OrderType testOrderType;
	
	@Before
	public void setup() throws Exception {
		List<OrderAttributeType> supportedAttributes = Arrays.asList(exampleOrderAttrTypeIsBillingExempt(),
		    exampleOrderAttrTypePriority());
		when(mockAttributeTypeDao.getOrderAttributeTypes(false)).thenReturn(supportedAttributes);
		
		ServiceRequestAttributeTranslatorImpl attributeTranslator = new ServiceRequestAttributeTranslatorImpl(
		        mockAttributeTypeDao);
		extensionTranslator = new ServiceRequestExtensionTranslatorImpl(attributeTranslator);
		
		translator = new BahmniServiceRequestTranslatorImpl();
		translator.setConceptTranslator(conceptTranslator);
		translator.setPatientReferenceTranslator(patientReferenceTranslator);
		translator.setEncounterReferenceTranslator(encounterReferenceTranslator);
		translator.setProviderReferenceTranslator(practitionerReferenceTranslator);
		translator.setOrderIdentifierTranslator(new OrderIdentifierTranslatorImpl());
		translator.setOrderTypeTranslator(orderTypeTranslator);
		translator.setServiceRequestPriorityTranslator(serviceRequestPriorityTranslator);
		translator.setServiceRequestValidator(serviceRequestValidator);
		translator.setOrderService(orderService);
		translator.setBahmniOrderReferenceTranslator(bahmniOrderReferenceTranslator);
		translator.setExtensionTranslator(extensionTranslator);
		translator.setServiceRequestStatusTranslator(new ServiceRequestStatusTranslatorImpl());
		
		ServiceRequestLocationReferenceResolverImpl orderLocationReferenceResolver = new ServiceRequestLocationReferenceResolverImpl(
		        locationReferenceTranslator, orderAttributeTypeDao, appContext);
		
		translator.setLocationReferenceResolver(orderLocationReferenceResolver);
		translator.setUserPractitionerReferenceTranslator(userPractitionerReferenceTranslator);
		translator.setDispositionOrderTypeResolver(dispositionOrderTypeResolver);
		translator.setAdministrationService(administrationService);
		org.mockito.Mockito.lenient().when(dispositionOrderTypeResolver.getAdtOrderTypeName()).thenReturn("ADT Order");
		
		orderConcept = new Concept();
		ConceptClass cc = new ConceptClass();
		cc.setName("Test");
		orderConcept.setConceptClass(cc);
		
		order = new Order();
		order.setUuid(SERVICE_REQUEST_UUID);
		order.setConcept(orderConcept);
		setOrderNumberByReflection(order, ORDER_NUMBER);
		
		OrderType ordertype = new OrderType();
		ordertype.setUuid(ORDER_TYPE_UUID);
		order.setOrderType(ordertype);
		
		discontinuedOrder = new Order();
		discontinuedOrder.setUuid(DISCONTINUED_ORDER_UUID);
		discontinuedOrder.setConcept(orderConcept);
		setOrderNumberByReflection(discontinuedOrder, DISCONTINUED_ORDER_NUMBER);
		discontinuedOrder.setPreviousOrder(order);
		
		// Setup test data for toOpenmrsType tests
		setupToOpenmrsTypeTestData();
	}
	
	private void setupToOpenmrsTypeTestData() {
		// Create test ServiceRequest
		serviceRequest = new ServiceRequest();
		serviceRequest.setId("test-service-request-id");
		serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
		serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);
		serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.ROUTINE);
		
		// Create test code
		CodeableConcept code = new CodeableConcept();
		Coding coding = new Coding();
		coding.setSystem("http://loinc.org");
		coding.setCode("12345-6");
		coding.setDisplay("Test Lab Order");
		code.addCoding(coding);
		serviceRequest.setCode(code);
		
		// Create test subject reference
		Reference subjectRef = new Reference();
		subjectRef.setReference("Patient/test-patient-uuid");
		serviceRequest.setSubject(subjectRef);
		
		// Create test encounter reference
		Reference encounterRef = new Reference();
		encounterRef.setReference("Encounter/test-encounter-uuid");
		serviceRequest.setEncounter(encounterRef);
		
		// Create test requester reference
		Reference requesterRef = new Reference();
		requesterRef.setReference("Practitioner/test-provider-uuid");
		serviceRequest.setRequester(requesterRef);
		
		// Create test OpenMRS objects
		testConcept = new Concept();
		testConcept.setUuid("test-concept-uuid");
		ConceptClass conceptClass = new ConceptClass();
		conceptClass.setName("Test");
		testConcept.setConceptClass(conceptClass);
		
		testPatient = new Patient();
		testPatient.setUuid("test-patient-uuid");
		
		testEncounter = new Encounter();
		testEncounter.setUuid("test-encounter-uuid");
		
		testProvider = new Provider();
		testProvider.setUuid("test-provider-uuid");
		
		testCareSetting = new CareSetting();
		testCareSetting.setUuid("test-care-setting-uuid");
		testCareSetting.setCareSettingType(CareSetting.CareSettingType.OUTPATIENT);
		
		testOrderType = new OrderType();
		testOrderType.setUuid("test-order-type-uuid");
		testOrderType.setName("Lab Order");
	}
	
	@Test
	public void toFhirResource_shouldTranslateToFhirResourceWithReplacesFieldGivenDiscontinuedOrder() {
		discontinuedOrder.setAction(Order.Action.DISCONTINUE);
		
		ServiceRequest result = translator.toFhirResource(discontinuedOrder);
		
		assertThat(result, notNullValue());
		assertThat(result.getId(), notNullValue());
		assertThat(result.getId(), equalTo(DISCONTINUED_ORDER_UUID));
		assertThat(result.getReplaces().get(0).getReference(), equalTo(PRIOR_SERVICE_REQUEST_REFERENCE));
		assertThat(result.getReplaces().get(0).getIdentifier().getValue(), equalTo(ORDER_NUMBER));
	}
	
	@Test
	public void toFhirResource_shouldReturnCodedOrderReasonAsReasonCode() {
		discontinuedOrder.setAction(Order.Action.DISCONTINUE);
		Concept reason = new Concept();
		discontinuedOrder.setOrderReason(reason);
		CodeableConcept codedReason = new CodeableConcept().setText("Order no longer required");
		when(conceptTranslator.toFhirResource(reason)).thenReturn(codedReason);
		
		ServiceRequest result = translator.toFhirResource(discontinuedOrder);
		
		assertThat(result.getReasonCode().size(), equalTo(1));
		assertThat(result.getReasonCodeFirstRep().getText(), equalTo("Order no longer required"));
	}
	
	@Test
	public void toFhirResource_shouldReturnNonCodedOrderReasonAsReasonCodeText() {
		discontinuedOrder.setAction(Order.Action.DISCONTINUE);
		discontinuedOrder.setOrderReasonNonCoded("Patient left");
		
		ServiceRequest result = translator.toFhirResource(discontinuedOrder);
		
		assertThat(result.getReasonCode().size(), equalTo(1));
		assertThat(result.getReasonCodeFirstRep().getText(), equalTo("Patient left"));
	}
	
	@Test
	public void toFhirResource_shouldNotReturnReasonCodeGivenOrderWithoutReason() {
		discontinuedOrder.setAction(Order.Action.DISCONTINUE);
		
		ServiceRequest result = translator.toFhirResource(discontinuedOrder);
		
		assertThat(result.getReasonCode().isEmpty(), equalTo(true));
	}
	
	@Test
	public void toFhirResource_shouldReturnOrderReasonAsReasonCodeGivenNewOrder() {
		order.setDateActivated(new Date());
		order.setOrderReasonNonCoded("Suspected infection");
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result.getReasonCode().size(), equalTo(1));
		assertThat(result.getReasonCodeFirstRep().getText(), equalTo("Suspected infection"));
	}
	
	@Test
	public void toFhirResource_shouldTranslateToFhirResourceWithReplacesFieldGivenRevisedOrder() {
		discontinuedOrder.setAction(Order.Action.REVISE);
		
		ServiceRequest result = translator.toFhirResource(discontinuedOrder);
		
		assertThat(result, notNullValue());
		assertThat(result.getId(), notNullValue());
		assertThat(result.getId(), equalTo(DISCONTINUED_ORDER_UUID));
		assertThat(result.getReplaces().get(0).getReference(), equalTo(PRIOR_SERVICE_REQUEST_REFERENCE));
		assertThat(result.getReplaces().get(0).getIdentifier().getValue(), equalTo(ORDER_NUMBER));
	}
	
	@Test
	public void toFhirResource_shouldTranslateToFhirResourceWithBasedOnFieldGivenRenewedOrder() {
		discontinuedOrder.setAction(Order.Action.RENEW);
		
		ServiceRequest result = translator.toFhirResource(discontinuedOrder);
		
		assertThat(result, notNullValue());
		assertThat(result.getId(), notNullValue());
		assertThat(result.getId(), equalTo(DISCONTINUED_ORDER_UUID));
		assertThat(result.getBasedOn().get(0).getReference(), equalTo(PRIOR_SERVICE_REQUEST_REFERENCE));
		assertThat(result.getBasedOn().get(0).getIdentifier().getValue(), equalTo(ORDER_NUMBER));
	}
	
	@Test
	public void toFhirResource_shouldTranslateToFhirResourceWithBasedOnFieldGivenNewOrderWithPreviousOrder() {
		String linkedOrderUuid = "test-linked-order-uuid";
		Order linkedOrder = new Order();
		linkedOrder.setUuid(linkedOrderUuid);
		linkedOrder.setAction(Order.Action.NEW);
		linkedOrder.setConcept(testConcept);
		linkedOrder.setPreviousOrder(order);
		linkedOrder.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(linkedOrder);
		
		assertThat(result, notNullValue());
		assertThat(result.getId(), notNullValue());
		assertThat(result.getId(), equalTo(linkedOrderUuid));
		assertThat(result.getBasedOn().get(0).getReference(), equalTo(PRIOR_SERVICE_REQUEST_REFERENCE));
		assertThat(result.getBasedOn().get(0).getIdentifier().getValue(), equalTo(ORDER_NUMBER));
	}
	
	@Test
	public void toFhirResource_shouldNotSetBasedOnFieldWhenNewOrderHasNoPreviousOrder() {
		order.setDateActivated(new Date());
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getBasedOn(), empty());
	}
	
	@Test
	public void toFhirResource_shouldTranslateOpenmrsOrderToFhirServiceRequest() {
		order.setDateActivated(new Date());
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getIntent(), equalTo(ServiceRequest.ServiceRequestIntent.ORDER));
	}
	
	@Test
	public void toFhirResource_shouldAddIdentifierToServiceRequest() {
		order.setDateActivated(new Date());
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getIdentifier(), notNullValue());
		assertThat(result.getIdentifier(), not(empty()));
		assertThat(result.getIdentifier().size(), greaterThanOrEqualTo(1));
		assertThat(result.getIdentifier().get(0).getValue(), equalTo(ORDER_NUMBER));
	}
	
	@Test
	public void toFhirResource_shouldTranslateOrderFromOnlyDateActivatedToActiveServiceRequest() {
		
		Calendar activationDate = Calendar.getInstance();
		activationDate.set(2000, Calendar.APRIL, 16);
		order.setDateActivated(activationDate.getTime());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.ACTIVE));
	}
	
	@Test
	public void toFhirResource_shouldTranslateOrderFromAutoExpireToCompleteServiceRequest() throws Exception {
		Date currentDate = new Date();
		Date dateOfActivation = minusDays(currentDate, 2);
		order.setDateActivated(dateOfActivation);
		order.setAutoExpireDate(minusDays(currentDate, 1));
		ServiceRequest result = translator.toFhirResource(order);
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.COMPLETED));
	}
	
	@Test
	public void toFhirResource_shouldTranslateOrderToActiveServiceRequest() throws Exception {
		Date currentDate = new Date();
		order.setDateActivated(minusDays(currentDate, 5));
		order.setAutoExpireDate(plusDays(currentDate, 2)); //2 days from now
		ServiceRequest result = translator.toFhirResource(order);
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.ACTIVE));
	}
	
	@Test
	public void toFhirResource_shouldTranslateOrderToCompletedServiceRequest() throws Exception {
		Date currentDate = new Date();
		order.setDateActivated(minusDays(currentDate, 5));
		order.setAutoExpireDate(minusDays(currentDate, 1));
		ServiceRequest result = translator.toFhirResource(order);
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.COMPLETED));
	}
	
	/**
	 * The order here is the order for discontinuing the previous order. This order by itself is
	 * completed, since no further action is required
	 * 
	 * @throws Exception
	 */
	@Test
	public void toFhirResource_shouldTranslateWrongOrderFromActiveToUnknownServiceRequest() throws Exception {
		Date currentDate = new Date();
		order.setDateActivated(minusDays(currentDate, 5));
		order.setAutoExpireDate(minusDays(currentDate, 1));
		order.setAction(Order.Action.DISCONTINUE);
		ServiceRequest result = translator.toFhirResource(order);
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.COMPLETED));
	}
	
	@Test
	public void toFhirResource_shouldTranslateWrongOrderFromCompleteToUnknownServiceRequest() throws Exception {
		Date currentDate = new Date();
		order.setDateActivated(minusDays(currentDate, 2));
		order.setAutoExpireDate(plusDays(currentDate, 2));
		order.setAction(Order.Action.NEW);
		OrderUtilTest.setDateStopped(order, currentDate);
		ServiceRequest result = translator.toFhirResource(order);
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.REVOKED));
	}
	
	@Test
	public void toFhirResource_shouldTranslateOrderFromOnlyAutoExpireToCompleteServiceRequest() throws Exception {
		
		Calendar date = Calendar.getInstance();
		date.set(2000, Calendar.APRIL, 16);
		order.setDateActivated(date.getTime());
		date.set(2015, Calendar.APRIL, 16);
		order.setAutoExpireDate(date.getTime());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.COMPLETED));
	}
	
	@Test
	public void toFhirResource_shouldTranslateOrderFromAutoExpireDateToCompleteServiceRequest() throws Exception {
		Date currentDate = new Date();
		order.setDateActivated(minusDays(currentDate, 2));
		order.setAutoExpireDate(minusDays(currentDate, 1));
		ServiceRequest result = translator.toFhirResource(order);
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.COMPLETED));
	}
	
	@Test
	public void toFhirResource_shouldTranslateFromNoDataToActiveServiceRequest() {
		order.setDateActivated(new Date());
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getStatus(), equalTo(ServiceRequest.ServiceRequestStatus.ACTIVE));
	}
	
	@Test
	public void toFhirResource_shouldTranslateCode() {
		Concept openmrsConcept = new Concept();
		ConceptClass cc = new ConceptClass();
		cc.setName("Test");
		openmrsConcept.setConceptClass(cc);
		
		order.setConcept(openmrsConcept);
		
		CodeableConcept codeableConcept = new CodeableConcept();
		
		Coding loincCoding = codeableConcept.addCoding();
		loincCoding.setSystem(LOINC_SYSTEM_URL);
		loincCoding.setCode(LOINC_CODE);
		
		when(conceptTranslator.toFhirResource(openmrsConcept)).thenReturn(codeableConcept);
		order.setDateActivated(new Date());
		
		CodeableConcept result = translator.toFhirResource(order).getCode();
		
		assertThat(result, notNullValue());
		assertThat(result.getCoding(), notNullValue());
		assertThat(result.getCoding(), hasItem(hasProperty("system", equalTo(LOINC_SYSTEM_URL))));
		assertThat(result.getCoding(), hasItem(hasProperty("code", equalTo(LOINC_CODE))));
	}
	
	@Test
	public void toFhirResource_shouldTranslateOccurrence() {
		Date fromDate = new Date();
		Date toDate = new Date();
		
		order.setDateActivated(fromDate);
		order.setAutoExpireDate(toDate);
		
		Period result = translator.toFhirResource(order).getOccurrencePeriod();
		
		assertThat(result, notNullValue());
		assertThat(result.getStart(), equalTo(fromDate));
		assertThat(result.getEnd(), equalTo(toDate));
	}
	
	@Test
	public void toFhirResource_shouldThrowErrorWithoutEffectiveStartDate() {
        order.setAutoExpireDate(new Date());
		IllegalArgumentException exception = Assert.assertThrows(IllegalArgumentException.class, () -> translator.toFhirResource(order));
		Assert.assertEquals("Can not determine status for order with no effective start date", exception.getMessage());
	}
	
	@Test
	public void toFhirResource_shouldTranslateOccurrenceWithMissingEffectiveEnd() {
		Date fromDate = new Date();
		
		order.setDateActivated(fromDate);
		
		Period result = translator.toFhirResource(order).getOccurrencePeriod();
		
		assertThat(result, notNullValue());
		assertThat(result.getStart(), equalTo(fromDate));
		assertThat(result.getEnd(), nullValue());
	}
	
	@Test
	public void toFhirResource_shouldTranslateOccurrenceFromScheduled() {
		Date fromDate = new Date();
		Date toDate = new Date();
		
		order.setUrgency(Order.Urgency.ON_SCHEDULED_DATE);
		order.setScheduledDate(fromDate);
		order.setAutoExpireDate(toDate);
		
		Period result = translator.toFhirResource(order).getOccurrencePeriod();
		
		assertThat(result, notNullValue());
		assertThat(result.getStart(), equalTo(fromDate));
		assertThat(result.getEnd(), equalTo(toDate));
	}
	
	@Test
	public void toFhirResource_shouldAddOrderAttributesAsExtensions() {
		OrderAttributeType attrType = exampleOrderAttrTypeIsBillingExempt();
		
		OrderAttribute attribute = mock(OrderAttribute.class);
		when(attribute.getAttributeType()).thenReturn(attrType);
		when(attribute.getValue()).thenReturn(true);
		order.addAttribute(attribute);
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getExtension(), notNullValue());
		assertThat(result.getExtension().size(), greaterThanOrEqualTo(1));
		assertThat(result.getExtension(),
		    hasItem(hasProperty("url", equalTo("http://fhir.bahmni.org/ext/service-request/is-billing-exempt"))));
		// Verify that the value is a BooleanType with value true
		assertThat(result.getExtension(), hasItem(hasProperty("value", hasProperty("value", equalTo(true)))));
	}
	
	@Test
	public void toOpenmrsType_shouldAddAttributesFromExtensions() {
		Extension extension = new Extension();
		extension.setUrl("http://fhir.bahmni.org/ext/service-request/is-billing-exempt");
		extension.setValue(new org.hl7.fhir.r4.model.StringType("true"));
		serviceRequest.addExtension(extension);
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getAttributes(), notNullValue());
		assertThat(result.getAttributes().size(), equalTo(1));
	}
	
	@Test
	public void toFhirResource_shouldTranslateSubject() {
		Patient subject = new Patient();
		Reference subjectReference = new Reference();
		
		subject.setUuid(PATIENT_UUID);
		order.setUuid(SERVICE_REQUEST_UUID);
		order.setPatient(subject);
		order.setDateActivated(new Date());
		subjectReference.setType(FhirConstants.PATIENT).setReference(FhirConstants.PATIENT + "/" + PATIENT_UUID);
		when(patientReferenceTranslator.toFhirResource(subject)).thenReturn(subjectReference);
		
		Reference result = translator.toFhirResource(order).getSubject();
		
		assertThat(result, notNullValue());
		assertThat(result.getReference(), containsString(PATIENT_UUID));
	}
	
	@Test
	public void toFhirResource_shouldTranslateEncounter() {
		Encounter encounter = new Encounter();
		Reference encounterReference = new Reference();
		
		encounter.setUuid(ENCOUNTER_UUID);
		order.setUuid(SERVICE_REQUEST_UUID);
		order.setEncounter(encounter);
		order.setDateActivated(new Date());
		encounterReference.setType(FhirConstants.ENCOUNTER).setReference(FhirConstants.ENCOUNTER + "/" + ENCOUNTER_UUID);
		when(encounterReferenceTranslator.toFhirResource(encounter)).thenReturn(encounterReference);
		
		Reference result = translator.toFhirResource(order).getEncounter();
		
		assertThat(result, notNullValue());
		assertThat(result.getReference(), containsString(ENCOUNTER_UUID));
	}
	
	@Test
	public void toFhirResource_shouldTranslateRequester() {
		
		Provider requester = new Provider();
		Reference requesterReference = new Reference();
		
		requester.setUuid(PRACTITIONER_UUID);
		order.setUuid(SERVICE_REQUEST_UUID);
		order.setOrderer(requester);
		order.setDateActivated(new Date());
		requesterReference.setType(FhirConstants.PRACTITIONER).setReference(
		    FhirConstants.PRACTITIONER + "/" + PRACTITIONER_UUID);
		when(practitionerReferenceTranslator.toFhirResource(requester)).thenReturn(requesterReference);
		
		Reference result = translator.toFhirResource(order).getRequester();
		
		assertThat(result, notNullValue());
		assertThat(result.getReference(), containsString(PRACTITIONER_UUID));
	}
	
	@Test
	public void shouldTranslateOpenMrsDateChangedToLastUpdatedDate() {
		order.setDateChanged(new Date());
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		assertThat(result, notNullValue());
		//assertThat(result.getMeta().getLastUpdated(), DateMatchers.sameDay(new Date()));
	}
	
	@Test
	public void shouldTranslateOpenMrsDateChangedToVersionId() {
		order.setDateChanged(new Date());
		order.setDateActivated(new Date());
		
		org.hl7.fhir.r4.model.ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getMeta().getVersionId(), notNullValue());
	}
	
	@Test
	public void shouldTranslateOpenMrsOrderTypeToCategory() {
		OrderType ordertype = new OrderType();
		ordertype.setUuid(ORDER_TYPE_UUID);
		ordertype.setName(ORDER_TYPE_NAME);
		order.setOrderType(ordertype);
		order.setOrderType(ordertype);
		order.setDateActivated(new Date());
		
		CodeableConcept codeableConcept = new CodeableConcept();
		Coding coding = new Coding();
		coding.setSystem(ORDER_TYPE_SYSTEM_URI);
		coding.setCode(ORDER_TYPE_UUID);
		coding.setDisplay(ORDER_TYPE_NAME);
		codeableConcept.addCoding(coding);
		
		when(orderTypeTranslator.toFhirResource(ordertype)).thenReturn(codeableConcept);
		
		org.hl7.fhir.r4.model.ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getCategory(), notNullValue());
		assertThat(result.getCategory(), equalTo(Collections.singletonList(codeableConcept)));
	}
	
	@Test
	public void toFhirResource_shouldSetPriorityUsingPriorityTranslator() {
		order.setUrgency(Order.Urgency.STAT);
		order.setDateActivated(new Date());
		when(serviceRequestPriorityTranslator.toFhirResource(Order.Urgency.STAT)).thenReturn(
		    ServiceRequest.ServiceRequestPriority.STAT);
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getPriority(), equalTo(ServiceRequest.ServiceRequestPriority.STAT));
		verify(serviceRequestPriorityTranslator).toFhirResource(Order.Urgency.STAT);
	}
	
	@Test
	public void toFhirResource_shouldAddLabTestConceptTypeExtensionWhenConceptClassIsLabTest() {
		Concept concept = new Concept();
		ConceptClass conceptClass = new ConceptClass();
		conceptClass.setName("LabTest");
		concept.setConceptClass(conceptClass);
		order.setConcept(concept);
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getExtension(), notNullValue());
		assertThat(result.getExtension().size(), equalTo(1));
		assertThat(result.getExtension().get(0).getUrl(), equalTo(BahmniFhirConstants.LAB_ORDER_CONCEPT_TYPE_EXTENSION_URL));
		assertThat(result.getExtension().get(0).getValue(), notNullValue());
		assertThat(((StringType) result.getExtension().get(0).getValue()).getValue(), equalTo("Test"));
	}
	
	@Test
	public void toFhirResource_shouldAddTestConceptTypeExtensionWhenConceptClassIsTest() {
		Concept concept = new Concept();
		ConceptClass conceptClass = new ConceptClass();
		conceptClass.setName("Test");
		concept.setConceptClass(conceptClass);
		order.setConcept(concept);
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getExtension(), notNullValue());
		assertThat(result.getExtension().size(), equalTo(1));
		assertThat(result.getExtension().get(0).getUrl(), equalTo(BahmniFhirConstants.LAB_ORDER_CONCEPT_TYPE_EXTENSION_URL));
		assertThat(result.getExtension().get(0).getValue(), notNullValue());
		assertThat(((StringType) result.getExtension().get(0).getValue()).getValue(), equalTo("Test"));
	}
	
	@Test
	public void toFhirResource_shouldAddLabSetConceptTypeExtensionWhenConceptClassIsLabSet() {
		Concept concept = new Concept();
		ConceptClass conceptClass = new ConceptClass();
		conceptClass.setName("LabSet");
		concept.setConceptClass(conceptClass);
		order.setConcept(concept);
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getExtension(), notNullValue());
		assertThat(result.getExtension().size(), equalTo(1));
		assertThat(result.getExtension().get(0).getUrl(), equalTo(BahmniFhirConstants.LAB_ORDER_CONCEPT_TYPE_EXTENSION_URL));
		assertThat(result.getExtension().get(0).getValue(), notNullValue());
		assertThat(((StringType) result.getExtension().get(0).getValue()).getValue(), equalTo("Panel"));
	}
	
	@Test
	public void toFhirResource_shouldNotAddExtensionWhenConceptClassIsNotLabTestOrTestOrLabSet() {
		Concept concept = new Concept();
		ConceptClass conceptClass = new ConceptClass();
		conceptClass.setName("Other");
		concept.setConceptClass(conceptClass);
		order.setConcept(concept);
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getExtension(), empty());
	}
	
	private void setOrderNumberByReflection(Order order, String orderNumber) throws Exception {
		Class<? extends Order> clazz = order.getClass();
		Field orderNumberField = clazz.getDeclaredField("orderNumber");
		boolean isAccessible = orderNumberField.isAccessible();
		if (!isAccessible) {
			orderNumberField.setAccessible(true);
		}
		orderNumberField.set(((Order) order), orderNumber);
	}
	
	@Test
	public void toOpenmrsType_shouldTranslateCompleteServiceRequestToOrder() {
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify result
		assertThat(result, notNullValue());
		assertThat(result.getAction(), equalTo(Order.Action.NEW));
		assertThat(result.getCareSetting(), equalTo(testCareSetting));
		assertThat(result.getOrderType(), equalTo(testOrderType));
		assertThat(result.getConcept(), equalTo(testConcept));
		assertThat(result.getPatient(), equalTo(testPatient));
		assertThat(result.getEncounter(), equalTo(testEncounter));
		assertThat(result.getOrderer(), equalTo(testProvider));
		assertThat(result.getUrgency(), equalTo(Order.Urgency.ROUTINE));
		
		// Verify mock interactions
		verify(serviceRequestValidator).validate(serviceRequest);
		verify(conceptTranslator).toOpenmrsType(serviceRequest.getCode());
		verify(patientReferenceTranslator).toOpenmrsType(serviceRequest.getSubject());
		verify(encounterReferenceTranslator).toOpenmrsType(serviceRequest.getEncounter());
		verify(practitionerReferenceTranslator).toOpenmrsType(serviceRequest.getRequester());
		verify(serviceRequestPriorityTranslator).toOpenmrsType(serviceRequest.getPriority());
		verify(orderService).getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString());
		verify(orderService).getOrderTypeByConcept(testConcept);
	}
	
	@Test
	public void toOpenmrsType_shouldUseDispositionResolverFallbackWhenOrderTypeByConceptIsNull() {
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(null);
		when(dispositionOrderTypeResolver.resolve(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify fallback resolver's OrderType was set on the saved Order
		assertThat(result, notNullValue());
		assertThat(result.getOrderType(), equalTo(testOrderType));
		verify(orderService).getOrderTypeByConcept(testConcept);
		verify(dispositionOrderTypeResolver).resolve(testConcept);
	}
	
	@Test
	public void toOpenmrsType_shouldSetScheduledDateAndUrgencyForAdtOrderWhenOccurrenceDateTimeIsPresent() {
		testOrderType.setName("ADT Order");
		Date occurrenceDate = new Date();
		serviceRequest.setOccurrence(new DateTimeType(occurrenceDate));
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		when(administrationService.getGlobalProperty("bahmni.admitOrder.visibilityWindowDays")).thenReturn("3");
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getScheduledDate(), equalTo(occurrenceDate));
		assertThat(result.getUrgency(), equalTo(Order.Urgency.ON_SCHEDULED_DATE));
		assertThat(result.getAutoExpireDate(), equalTo(org.apache.commons.lang3.time.DateUtils.addDays(occurrenceDate, 3)));
	}
	
	@Test
	public void toOpenmrsType_shouldDefaultAutoExpireWindowWhenGlobalPropertyIsNotConfigured() {
		testOrderType.setName("ADT Order");
		Date occurrenceDate = new Date();
		serviceRequest.setOccurrence(new DateTimeType(occurrenceDate));
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		when(administrationService.getGlobalProperty("bahmni.admitOrder.visibilityWindowDays")).thenReturn(null);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getAutoExpireDate(), equalTo(org.apache.commons.lang3.time.DateUtils.addDays(occurrenceDate, 1)));
	}
	
	@Test
	public void toOpenmrsType_shouldDefaultAutoExpireWindowWhenGlobalPropertyIsNotNumeric() {
		testOrderType.setName("ADT Order");
		Date occurrenceDate = new Date();
		serviceRequest.setOccurrence(new DateTimeType(occurrenceDate));
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		when(administrationService.getGlobalProperty("bahmni.admitOrder.visibilityWindowDays")).thenReturn("not-a-number");
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getAutoExpireDate(), equalTo(org.apache.commons.lang3.time.DateUtils.addDays(occurrenceDate, 1)));
	}
	
	@Test
	public void toOpenmrsType_shouldLeaveAutoExpireDateNullForAdtOrderWithoutOccurrence() {
		testOrderType.setName("ADT Order");
		serviceRequest.setOccurrence(null);
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getScheduledDate(), nullValue());
		assertThat(result.getAutoExpireDate(), nullValue());
	}
	
	@Test
	public void toOpenmrsType_shouldKeepPriorityAndIgnoreOccurrenceForNonAdtOrder() {
		Date occurrenceDate = new Date();
		serviceRequest.setOccurrence(new DateTimeType(occurrenceDate));
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.STAT);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getScheduledDate(), nullValue());
		assertThat(result.getUrgency(), equalTo(Order.Urgency.STAT));
	}
	
	@Test
	public void toOpenmrsType_shouldNotSetScheduledDateWhenOccurrenceIsAbsent() {
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getScheduledDate(), nullValue());
		assertThat(result.getUrgency(), equalTo(Order.Urgency.ROUTINE));
	}
	
	@Test
	public void toOpenmrsType_shouldTranslateMinimalServiceRequestToOrder() {
		// Create minimal ServiceRequest with only required fields
		ServiceRequest minimalRequest = new ServiceRequest();
		CodeableConcept code = new CodeableConcept();
		code.addCoding().setCode("minimal-test");
		minimalRequest.setCode(code);
		
		Reference subjectRef = new Reference();
		subjectRef.setReference("Patient/minimal-patient");
		minimalRequest.setSubject(subjectRef);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(minimalRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(minimalRequest.getSubject())).thenReturn(testPatient);
		when(serviceRequestPriorityTranslator.toOpenmrsType(null)).thenReturn(null);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(minimalRequest);
		
		// Verify result
		assertThat(result, notNullValue());
		assertThat(result.getAction(), equalTo(Order.Action.NEW));
		assertThat(result.getCareSetting(), equalTo(testCareSetting));
		assertThat(result.getOrderType(), equalTo(testOrderType));
		assertThat(result.getConcept(), equalTo(testConcept));
		assertThat(result.getPatient(), equalTo(testPatient));
		assertThat(result.getEncounter(), nullValue());
		assertThat(result.getOrderer(), nullValue());
		assertThat(result.getUrgency(), nullValue());
		
		// Verify validator was called
		verify(serviceRequestValidator).validate(minimalRequest);
	}
	
	@Test(expected = InvalidRequestException.class)
	public void toOpenmrsType_shouldThrowExceptionWhenValidationFails() {
		// Setup validator to throw exception
		doThrow(new InvalidRequestException("Invalid ServiceRequest")).when(serviceRequestValidator)
		        .validate(serviceRequest);
		
		// Execute - should throw exception
		translator.toOpenmrsType(serviceRequest);
	}
	
	@Test
	public void toOpenmrsType_shouldSetConstantsCorrectly() {
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify constants are set correctly
		assertThat(result.getAction(), equalTo(Order.Action.NEW));
		assertThat(result.getCareSetting(), equalTo(testCareSetting));
		assertThat(result.getOrderType(), equalTo(testOrderType));
		
		// Verify OrderService was called with correct parameters
		verify(orderService).getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString());
		verify(orderService).getOrderTypeByConcept(testConcept);
	}
	
	@Test
	public void toOpenmrsType_shouldHandleNullOptionalFields() {
		// Create ServiceRequest with null optional fields
		ServiceRequest requestWithNulls = new ServiceRequest();
		requestWithNulls.setCode(serviceRequest.getCode());
		requestWithNulls.setSubject(serviceRequest.getSubject());
		requestWithNulls.setEncounter(null);
		requestWithNulls.setRequester(null);
		requestWithNulls.setPriority(null);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(requestWithNulls.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(requestWithNulls.getSubject())).thenReturn(testPatient);
		when(serviceRequestPriorityTranslator.toOpenmrsType(null)).thenReturn(null);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(requestWithNulls);
		
		// Verify null fields are handled gracefully
		assertThat(result, notNullValue());
		assertThat(result.getEncounter(), nullValue());
		assertThat(result.getOrderer(), nullValue());
		assertThat(result.getUrgency(), nullValue());
		
		// Verify translators were called with null values
		verify(encounterReferenceTranslator).toOpenmrsType(any());
		verify(practitionerReferenceTranslator).toOpenmrsType(any());
		verify(serviceRequestPriorityTranslator).toOpenmrsType(any());
	}
	
	@Test
	public void toOpenmrsType_shouldHandleTranslatorsReturningNull() {
		// Setup translators to return null
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(null);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(null);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(null);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(null);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(null);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(null)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify order is still created with null values
		assertThat(result, notNullValue());
		assertThat(result.getConcept(), nullValue());
		assertThat(result.getPatient(), nullValue());
		assertThat(result.getEncounter(), nullValue());
		assertThat(result.getOrderer(), nullValue());
		assertThat(result.getUrgency(), nullValue());
		
		// Verify constants are still set
		assertThat(result.getAction(), equalTo(Order.Action.NEW));
		assertThat(result.getCareSetting(), equalTo(testCareSetting));
		assertThat(result.getOrderType(), equalTo(testOrderType));
	}
	
	@Test
	public void toOpenmrsType_shouldCallPriorityTranslatorWithCorrectParameter() {
		serviceRequest.setPriority(ServiceRequest.ServiceRequestPriority.STAT);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(ServiceRequest.ServiceRequestPriority.STAT)).thenReturn(
		    Order.Urgency.STAT);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		translator.toOpenmrsType(serviceRequest);
		
		// Verify priority translator is called with correct parameter
		verify(serviceRequestPriorityTranslator).toOpenmrsType(ServiceRequest.ServiceRequestPriority.STAT);
	}
	
	@Test
	public void toOpenmrsType_shouldVerifyAllTranslatorsAreCalled() {
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		translator.toOpenmrsType(serviceRequest);
		
		// Verify all translators and services are called exactly once
		verify(serviceRequestValidator, times(1)).validate(serviceRequest);
		verify(conceptTranslator, times(1)).toOpenmrsType(serviceRequest.getCode());
		verify(patientReferenceTranslator, times(1)).toOpenmrsType(serviceRequest.getSubject());
		verify(encounterReferenceTranslator, times(1)).toOpenmrsType(serviceRequest.getEncounter());
		verify(practitionerReferenceTranslator, times(1)).toOpenmrsType(serviceRequest.getRequester());
		verify(serviceRequestPriorityTranslator, times(1)).toOpenmrsType(serviceRequest.getPriority());
		verify(orderService, times(1)).getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString());
		verify(orderService, times(1)).getOrderTypeByConcept(testConcept);
	}
	
	@Test
	public void toOpenmrsType_shouldHandleComplexCodeableConcept() {
		// Create complex CodeableConcept with multiple codings
		CodeableConcept complexCode = new CodeableConcept();
		complexCode.addCoding().setSystem("http://loinc.org").setCode("12345-6").setDisplay("Primary Test");
		complexCode.addCoding().setSystem("http://snomed.info/sct").setCode("67890").setDisplay("Secondary Test");
		complexCode.setText("Complex Lab Test");
		
		serviceRequest.setCode(complexCode);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(complexCode)).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify concept is properly translated
		assertThat(result.getConcept(), equalTo(testConcept));
		verify(conceptTranslator).toOpenmrsType(complexCode);
	}
	
	@Test
	public void toOpenmrsType_shouldSetOrderTypeBasedOnConcept() {
		// Create different concept for different order type
		Concept labConcept = new Concept();
		labConcept.setUuid("lab-concept-uuid");
		ConceptClass labConceptClass = new ConceptClass();
		labConceptClass.setName("LabTest");
		labConcept.setConceptClass(labConceptClass);
		
		OrderType labOrderType = new OrderType();
		labOrderType.setUuid("lab-order-type-uuid");
		labOrderType.setName("Lab Order Type");
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(labConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(labConcept)).thenReturn(labOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify order type is set based on concept
		assertThat(result.getOrderType(), equalTo(labOrderType));
		verify(orderService).getOrderTypeByConcept(labConcept);
	}
	
	@Test
	public void toOpenmrsType_shouldSetCommentToFulfillerWhenNoteIsPresent() {
		String noteText = "Please expedite this lab test";
		
		// Add note to ServiceRequest
		Annotation note = new Annotation();
		note.setText(noteText);
		serviceRequest.addNote(note);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify commentToFulfiller is set
		assertThat(result, notNullValue());
		assertThat(result.getCommentToFulfiller(), notNullValue());
		assertThat(result.getCommentToFulfiller(), equalTo(noteText));
	}
	
	@Test
	public void toOpenmrsType_shouldNotSetCommentToFulfillerWhenNoteListIsEmpty() {
		// Ensure ServiceRequest has no notes
		serviceRequest.setNote(new ArrayList<>());
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify commentToFulfiller is not set
		assertThat(result, notNullValue());
		assertThat(result.getCommentToFulfiller(), nullValue());
	}
	
	@Test
	public void toOpenmrsType_shouldNotSetCommentToFulfillerWhenNoteHasNoText() {
		// Add note without text to ServiceRequest
		Annotation note = new Annotation();
		// Don't set text on the annotation
		serviceRequest.addNote(note);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify commentToFulfiller is not set
		assertThat(result, notNullValue());
		assertThat(result.getCommentToFulfiller(), nullValue());
	}
	
	@Test
	public void toOpenmrsType_shouldUseOnlyFirstNoteWhenMultipleNotesArePresent() {
		String firstNoteText = "First note - this should be used";
		String secondNoteText = "Second note - this should be ignored";
		
		// Add multiple notes to ServiceRequest
		Annotation firstNote = new Annotation();
		firstNote.setText(firstNoteText);
		serviceRequest.addNote(firstNote);
		
		Annotation secondNote = new Annotation();
		secondNote.setText(secondNoteText);
		serviceRequest.addNote(secondNote);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify only first note is used as commentToFulfiller
		assertThat(result, notNullValue());
		assertThat(result.getCommentToFulfiller(), notNullValue());
		assertThat(result.getCommentToFulfiller(), equalTo(firstNoteText));
		assertThat(result.getCommentToFulfiller(), not(equalTo(secondNoteText)));
	}
	
	@Test
	public void toOpenmrsType_shouldNotSetCommentToFulfillerWhenNoteHasEmptyString() {
		// Add note with empty string - hasText() returns false for empty strings
		Annotation note = new Annotation();
		note.setText("");
		serviceRequest.addNote(note);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify commentToFulfiller is not set because hasText() returns false for empty strings
		assertThat(result, notNullValue());
		assertThat(result.getCommentToFulfiller(), nullValue());
	}
	
	@Test
	public void toOpenmrsType_shouldSetCommentToFulfillerWhenNoteHasNonEmptyText() {
		String textWithContent = "Test note content";
		
		// Add note with actual content
		Annotation note = new Annotation();
		note.setText(textWithContent);
		serviceRequest.addNote(note);
		
		// Setup mocks
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		// Execute
		Order result = translator.toOpenmrsType(serviceRequest);
		
		// Verify commentToFulfiller is set to the text content
		assertThat(result, notNullValue());
		assertThat(result.getCommentToFulfiller(), notNullValue());
		assertThat(result.getCommentToFulfiller(), equalTo(textWithContent));
	}
	
	@Test
	public void toFhirResource_shouldAddNoteWhenOrderHasCommentToFulfiller() {
		String commentText = "Please process urgently";
		order.setCommentToFulfiller(commentText);
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getNote(), notNullValue());
		assertThat(result.getNote().size(), equalTo(1));
		assertThat(result.getNote().get(0).getText(), equalTo(commentText));
	}
	
	@Test
	public void toFhirResource_shouldNotAddNoteWhenOrderHasNullCommentToFulfiller() {
		order.setCommentToFulfiller(null);
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getNote(), empty());
	}
	
	@Test
	public void toFhirResource_shouldNotAddNoteWhenOrderHasEmptyCommentToFulfiller() {
		order.setCommentToFulfiller("");
		order.setDateActivated(new Date());
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getNote(), empty());
	}
	
	@Test
	public void toOpenmrsType_shouldSetPreviousOrderWhenBasedOnIsPresent() {
		
		Reference basedOnRef = new Reference();
		basedOnRef.setReference("ServiceRequest/previous-order-uuid");
		basedOnRef.setType("ServiceRequest");
		serviceRequest.addBasedOn(basedOnRef);
		
		Order previousOrder = new Order();
		previousOrder.setUuid("previous-order-uuid");
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		when(bahmniOrderReferenceTranslator.toOpenmrsType(basedOnRef)).thenReturn(previousOrder);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result, notNullValue());
		assertThat(result.getPreviousOrder(), notNullValue());
		assertThat(result.getPreviousOrder(), equalTo(previousOrder));
		verify(bahmniOrderReferenceTranslator).toOpenmrsType(basedOnRef);
	}
	
	@Test
	public void toOpenmrsType_shouldNotSetPreviousOrderWhenBasedOnIsEmpty() {
		serviceRequest.setBasedOn(new ArrayList<>());

		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);

		Order result = translator.toOpenmrsType(serviceRequest);

		assertThat(result, notNullValue());
		assertThat(result.getPreviousOrder(), nullValue());
		verifyNoInteractions(bahmniOrderReferenceTranslator);
	}
	
	@Test(expected = InvalidRequestException.class)
	public void toOpenmrsType_shouldThrowExceptionWhenMultipleBasedOnReferencesArePresent() {
		Reference basedOnRef1 = new Reference();
		basedOnRef1.setReference("ServiceRequest/previous-order-uuid-1");
		basedOnRef1.setType("ServiceRequest");
		serviceRequest.addBasedOn(basedOnRef1);
		
		Reference basedOnRef2 = new Reference();
		basedOnRef2.setReference("ServiceRequest/previous-order-uuid-2");
		basedOnRef2.setType("ServiceRequest");
		serviceRequest.addBasedOn(basedOnRef2);
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		
		translator.toOpenmrsType(serviceRequest);
	}
	
	@Test
	public void toFhirResource_shouldSetAuthoredOnFromDateActivated() {
		Date dateActivated = new Date();
		order.setDateActivated(dateActivated);
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getAuthoredOn(), equalTo(dateActivated));
	}
	
	@Test
	public void toFhirResource_shouldSetAuthoredOnFromDateCreatedWhenDateActivatedIsNull() {
		Date dateCreated = new Date();
		order.setDateCreated(dateCreated);
		order.setUrgency(Order.Urgency.ON_SCHEDULED_DATE);
		order.setScheduledDate(dateCreated);
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getAuthoredOn(), equalTo(dateCreated));
	}
	
	@Test
	public void toFhirResource_shouldAddFulfillerCommentAsNote() {
		order.setDateActivated(new Date());
		order.setFulfillerComment("Lab result reviewed");
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getNote(), hasSize(1));
		assertThat(result.getNote().get(0).getText(), equalTo("Lab result reviewed"));
	}
	
	@Test
	public void toFhirResource_shouldNotAddFulfillerCommentNoteWhenNull() {
		order.setDateActivated(new Date());
		order.setFulfillerComment(null);
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getNote(), empty());
	}
	
	@Test
	public void toFhirResource_shouldMapChangedByToExtension() {
		order.setDateActivated(new Date());
		User changedBy = new User();
		changedBy.setUuid("changed-by-uuid");
		Date dateChanged = new Date();
		order.setChangedBy(changedBy);
		order.setDateChanged(dateChanged);
		
		Reference changedByRef = new Reference("Practitioner/changed-by-uuid");
		when(userPractitionerReferenceTranslator.toFhirResource(changedBy)).thenReturn(changedByRef);
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		Extension updatedByExt = result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_UPDATED_BY);
		assertThat(updatedByExt, notNullValue());
		assertThat(((Reference) updatedByExt.getValue()).getReference(), equalTo("Practitioner/changed-by-uuid"));
		
		Extension updatedOnExt = result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_UPDATED_ON);
		assertThat(updatedOnExt, notNullValue());
		assertThat(((DateTimeType) updatedOnExt.getValue()).getValue(), equalTo(dateChanged));
	}
	
	@Test
	public void toFhirResource_shouldNotAddChangedByExtensionWhenNull() {
		order.setDateActivated(new Date());
		order.setChangedBy(null);
		
		ServiceRequest result = translator.toFhirResource(order);
		
		assertThat(result, notNullValue());
		assertThat(result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_UPDATED_BY), nullValue());
		assertThat(result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_UPDATED_ON), nullValue());
	}
	
	@Test
	public void toFhirResource_shouldAddOrderShortNameExtensionWhenConceptHasShortName() {
		order.setDateActivated(new Date());

		ConceptClass conceptClass = new ConceptClass();
		conceptClass.setName("Other");
		Concept mockConcept = mock(Concept.class);
		when(mockConcept.getConceptClass()).thenReturn(conceptClass);

		ConceptName shortConceptName = new ConceptName();
		shortConceptName.setName("BG");
		when(mockConcept.getShortNameInLocale(Locale.ENGLISH)).thenReturn(shortConceptName);

		order.setConcept(mockConcept);

		ServiceRequest result;
		try (MockedStatic<Context> contextMock = mockStatic(Context.class)) {
			contextMock.when(Context::getLocale).thenReturn(Locale.ENGLISH);
			result = translator.toFhirResource(order);
		}

		assertThat(result, notNullValue());
		Extension ext = result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_ORDER_SHORT_NAME);
		assertThat(ext, notNullValue());
		assertThat(((StringType) ext.getValue()).getValue(), equalTo("BG"));
	}
	
	@Test
	public void toFhirResource_shouldNotAddOrderShortNameExtensionWhenConceptHasNoShortName() {
		order.setDateActivated(new Date());

		ConceptClass conceptClass = new ConceptClass();
		conceptClass.setName("Other");
		Concept mockConcept = mock(Concept.class);
		when(mockConcept.getConceptClass()).thenReturn(conceptClass);
		when(mockConcept.getShortNameInLocale(Locale.ENGLISH)).thenReturn(null);

		order.setConcept(mockConcept);

		ServiceRequest result;
		try (MockedStatic<Context> contextMock = mockStatic(Context.class)) {
			contextMock.when(Context::getLocale).thenReturn(Locale.ENGLISH);
			result = translator.toFhirResource(order);
		}

		assertThat(result, notNullValue());
		assertThat(result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_ORDER_SHORT_NAME), nullValue());
	}
	
	private Reference stubRevokedRequestReplacing(Order priorOrder) {
		serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.REVOKED);
		Reference replacesRef = new Reference("ServiceRequest/previous-order-uuid");
		serviceRequest.addReplaces(replacesRef);
		
		when(conceptTranslator.toOpenmrsType(serviceRequest.getCode())).thenReturn(testConcept);
		when(patientReferenceTranslator.toOpenmrsType(serviceRequest.getSubject())).thenReturn(testPatient);
		when(encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter())).thenReturn(testEncounter);
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(testProvider);
		when(serviceRequestPriorityTranslator.toOpenmrsType(serviceRequest.getPriority())).thenReturn(Order.Urgency.ROUTINE);
		when(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString())).thenReturn(
		    testCareSetting);
		when(orderService.getOrderTypeByConcept(testConcept)).thenReturn(testOrderType);
		when(bahmniOrderReferenceTranslator.toOpenmrsType(replacesRef)).thenReturn(priorOrder);
		return replacesRef;
	}
	
	private Order priorOrderToCancel() {
		Order prior = new Order();
		prior.setUuid("previous-order-uuid");
		prior.setConcept(testConcept);
		prior.setOrderType(testOrderType);
		prior.setCareSetting(testCareSetting);
		prior.setOrderer(testProvider);
		return prior;
	}
	
	@Test
	public void toOpenmrsType_shouldCreateDiscontinuationOrderWithCodedReasonAndNoteGivenRevokedRequestReplacingOrder() {
		Order prior = priorOrderToCancel();
		stubRevokedRequestReplacing(prior);
		CodeableConcept reason = new CodeableConcept().addCoding(new Coding().setCode("reason-uuid"));
		serviceRequest.addReasonCode(reason);
		serviceRequest.addNote(new Annotation().setText("not needed anymore"));
		Concept reasonConcept = new Concept();
		when(conceptTranslator.toOpenmrsType(reason)).thenReturn(reasonConcept);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result.getAction(), equalTo(Order.Action.DISCONTINUE));
		assertThat(result.getPreviousOrder(), equalTo(prior));
		assertThat(result.getOrderReason(), equalTo(reasonConcept));
		assertThat(result.getOrderReasonNonCoded(), nullValue());
		assertThat(result.getCommentToFulfiller(), equalTo("not needed anymore"));
		assertThat(result.getDateActivated(), notNullValue());
		assertThat(result.getOrderType(), equalTo(testOrderType));
		assertThat(result.getCareSetting(), equalTo(testCareSetting));
	}
	
	@Test
	public void toOpenmrsType_shouldSetNonCodedReasonGivenRevokedRequestWithTextOnlyReason() {
		stubRevokedRequestReplacing(priorOrderToCancel());
		serviceRequest.addReasonCode(new CodeableConcept().setText("patient refused"));
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result.getAction(), equalTo(Order.Action.DISCONTINUE));
		assertThat(result.getOrderReason(), nullValue());
		assertThat(result.getOrderReasonNonCoded(), equalTo("patient refused"));
	}
	
	@Test
	public void toOpenmrsType_shouldFallBackToTextWhenCodedReasonCannotBeResolved() {
		stubRevokedRequestReplacing(priorOrderToCancel());
		CodeableConcept reason = new CodeableConcept().setText("patient refused").addCoding(new Coding().setCode("unknown"));
		serviceRequest.addReasonCode(reason);
		when(conceptTranslator.toOpenmrsType(reason)).thenReturn(null);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result.getOrderReason(), nullValue());
		assertThat(result.getOrderReasonNonCoded(), equalTo("patient refused"));
	}
	
	@Test
	public void toOpenmrsType_shouldDefaultOrdererFromPriorOrderWhenNotProvided() {
		Order prior = priorOrderToCancel();
		stubRevokedRequestReplacing(prior);
		serviceRequest.addReasonCode(new CodeableConcept().setText("reason"));
		when(practitionerReferenceTranslator.toOpenmrsType(serviceRequest.getRequester())).thenReturn(null);
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result.getOrderer(), equalTo(testProvider));
	}
	
	@Test(expected = InvalidRequestException.class)
	public void toOpenmrsType_shouldThrowWhenRevokedRequestHasNoReason() {
		stubRevokedRequestReplacing(priorOrderToCancel());
		
		translator.toOpenmrsType(serviceRequest);
	}
	
	@Test(expected = InvalidRequestException.class)
	public void toOpenmrsType_shouldThrowWhenReplacedOrderCannotBeResolved() {
		stubRevokedRequestReplacing(null);
		serviceRequest.addReasonCode(new CodeableConcept().setText("reason"));
		
		translator.toOpenmrsType(serviceRequest);
	}
	
	@Test(expected = InvalidRequestException.class)
	public void toOpenmrsType_shouldThrowWhenReplacedOrderIsDrugOrder() {
		stubRevokedRequestReplacing(new DrugOrder());
		serviceRequest.addReasonCode(new CodeableConcept().setText("reason"));
		
		translator.toOpenmrsType(serviceRequest);
	}
	
	@Test(expected = InvalidRequestException.class)
	public void toOpenmrsType_shouldThrowWhenMultipleReplacesReferencesArePresent() {
		stubRevokedRequestReplacing(priorOrderToCancel());
		serviceRequest.addReplaces(new Reference("ServiceRequest/another-order-uuid"));
		serviceRequest.addReasonCode(new CodeableConcept().setText("reason"));
		
		translator.toOpenmrsType(serviceRequest);
	}
	
	@Test
	public void toOpenmrsType_shouldTreatActiveRequestWithReplacesAsDiscontinuation() {
		Order prior = priorOrderToCancel();
		stubRevokedRequestReplacing(prior);
		serviceRequest.setStatus(ServiceRequest.ServiceRequestStatus.ACTIVE);
		serviceRequest.addReasonCode(new CodeableConcept().setText("reason"));
		
		Order result = translator.toOpenmrsType(serviceRequest);
		
		assertThat(result.getAction(), equalTo(Order.Action.DISCONTINUE));
		assertThat(result.getPreviousOrder(), equalTo(prior));
	}
}
