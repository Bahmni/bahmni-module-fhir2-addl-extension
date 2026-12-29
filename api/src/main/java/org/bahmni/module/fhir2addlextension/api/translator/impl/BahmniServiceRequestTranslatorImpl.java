package org.bahmni.module.fhir2addlextension.api.translator.impl;

import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import lombok.AccessLevel;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.bahmni.module.fhir2addlextension.api.service.DispositionOrderTypeResolver;
import org.bahmni.module.fhir2addlextension.api.service.ServiceRequestLocationReferenceResolver;
import org.bahmni.module.fhir2addlextension.api.translator.BahmniOrderReferenceTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.OrderTypeTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.ServiceRequestPriorityTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.ServiceRequestExtensionTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.ServiceRequestAttributeTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.ServiceRequestStatusTranslator;
import org.bahmni.module.fhir2addlextension.api.validators.ServiceRequestValidator;
import org.hl7.fhir.r4.model.*;
import org.openmrs.Concept;
import org.openmrs.DrugOrder;
import org.openmrs.Encounter;
import org.openmrs.Order;
import org.openmrs.OrderAttribute;
import org.openmrs.OrderType;
import org.openmrs.Provider;
import org.openmrs.CareSetting;
import org.openmrs.User;
import org.openmrs.ConceptName;
import org.openmrs.api.AdministrationService;
import org.openmrs.api.OrderService;
import org.openmrs.module.fhir2.api.translators.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import org.openmrs.api.context.Context;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.Validate.notNull;
import static org.apache.commons.lang3.time.DateUtils.addDays;
import static org.openmrs.module.fhir2.api.translators.impl.FhirTranslatorUtils.getLastUpdated;
import static org.openmrs.module.fhir2.api.translators.impl.FhirTranslatorUtils.getVersionId;
import static org.openmrs.module.fhir2.api.translators.impl.ReferenceHandlingTranslator.createOrderReference;

@Primary
@Component
@Setter(AccessLevel.PACKAGE)
@Slf4j
public class BahmniServiceRequestTranslatorImpl implements ServiceRequestTranslator<Order> {
	
	@Autowired
	private ConceptTranslator conceptTranslator;
	
	@Autowired
	private PatientReferenceTranslator patientReferenceTranslator;
	
	@Autowired
	private EncounterReferenceTranslator<Encounter> encounterReferenceTranslator;
	
	@Autowired
	private PractitionerReferenceTranslator<Provider> providerReferenceTranslator;
	
	@Autowired
	private OrderIdentifierTranslator orderIdentifierTranslator;
	
	@Autowired
	private OrderTypeTranslator orderTypeTranslator;
	
	@Autowired
	private ServiceRequestPriorityTranslator serviceRequestPriorityTranslator;
	
	@Autowired
	private OrderService orderService;
	
	@Autowired
	private ServiceRequestValidator serviceRequestValidator;
	
	@Autowired
	private ServiceRequestLocationReferenceResolver locationReferenceResolver;
	
	@Autowired
	private BahmniOrderReferenceTranslator bahmniOrderReferenceTranslator;
	
	@Autowired
	private ServiceRequestExtensionTranslator extensionTranslator;
	
	@Autowired
	private ServiceRequestStatusTranslator serviceRequestStatusTranslator;
	
	@Autowired
	private PractitionerReferenceTranslator<User> userPractitionerReferenceTranslator;
	
	@Autowired
	private DispositionOrderTypeResolver dispositionOrderTypeResolver;
	
	@Autowired
	@Qualifier("adminService")
	private AdministrationService administrationService;
	
	private static final String PROP_ADMIT_ORDER_VISIBILITY_WINDOW_DAYS = "bahmni.admitOrder.visibilityWindowDays";
	
	private static final int DEFAULT_VISIBILITY_WINDOW_DAYS = 1;
	
	@Override
	public ServiceRequest toFhirResource(@Nonnull Order order) {
		notNull(order, "The TestOrder object should not be null");

		ServiceRequest serviceRequest = new ServiceRequest();

		serviceRequest.setId(order.getUuid());

		serviceRequest.setStatus(serviceRequestStatusTranslator.toFhirResource(order));

		serviceRequest.setCode(conceptTranslator.toFhirResource(order.getConcept()));

		serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);

		serviceRequest.setPriority(serviceRequestPriorityTranslator.toFhirResource(order.getUrgency()));

		serviceRequest.setSubject(patientReferenceTranslator.toFhirResource(order.getPatient()));

		serviceRequest.setEncounter(encounterReferenceTranslator.toFhirResource(order.getEncounter()));

		serviceRequest.setRequester(providerReferenceTranslator.toFhirResource(order.getOrderer()));

		serviceRequest.setOccurrence(new Period().setStart(order.getEffectiveStartDate()).setEnd(
		    order.getEffectiveStopDate()));

        serviceRequest.addIdentifier(orderIdentifierTranslator.toFhirResource(order));

		if (order.getPreviousOrder() != null
		        && (order.getAction() == Order.Action.DISCONTINUE || order.getAction() == Order.Action.REVISE)) {
			serviceRequest.setReplaces((Collections.singletonList(createOrderReferenceInternal(order.getPreviousOrder())
			        .setIdentifier(orderIdentifierTranslator.toFhirResource(order.getPreviousOrder())))));
		} else if (order.getPreviousOrder() != null && (order.getAction() == Order.Action.RENEW || order.getAction() == Order.Action.NEW)) {
			serviceRequest.setBasedOn(Collections.singletonList(createOrderReferenceInternal(order.getPreviousOrder())
			        .setIdentifier(orderIdentifierTranslator.toFhirResource(order.getPreviousOrder()))));
		}

		Optional.ofNullable(locationReferenceResolver.getRequestedLocationReferenceForOrder(order)).ifPresent(reference -> {
			serviceRequest.setLocationReference(Collections.singletonList(reference));
		});

		serviceRequest.getMeta().setLastUpdated(getLastUpdated(order));
		serviceRequest.getMeta().setVersionId(getVersionId(order));

		serviceRequest.setCategory(Collections.singletonList(orderTypeTranslator.toFhirResource(order.getOrderType())));

		Extension extension = determineLabOrderConceptTypeExtension(order);
		if (extension != null) {
			serviceRequest.addExtension(extension);
		}

		if (order.getCommentToFulfiller() != null && !order.getCommentToFulfiller().isEmpty()) {
			serviceRequest.addNote(new Annotation().setText(order.getCommentToFulfiller()));
		}

		mapOrderReasonToFhir(order, serviceRequest);

		// Add order attributes as extensions
		if (!order.getActiveAttributes().isEmpty()) {
			order.getActiveAttributes().forEach(attribute -> extensionTranslator.getAttributeTranslator(attribute)
                    .map(translator -> translator.toFhirResource(attribute))
                    .ifPresent(serviceRequest::addExtension));
		}

		serviceRequest.setAuthoredOn(order.getDateActivated() != null ? order.getDateActivated() : order.getDateCreated());

		if (order.getFulfillerComment() != null && !order.getFulfillerComment().isEmpty()) {
			serviceRequest.addNote(new Annotation().setText(order.getFulfillerComment()));
		}

		if (order.getChangedBy() != null) {
			Reference changedByRef = userPractitionerReferenceTranslator.toFhirResource(order.getChangedBy());
			if (changedByRef != null) {
				serviceRequest.addExtension(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_UPDATED_BY, changedByRef);
			}
			if (order.getDateChanged() != null) {
				serviceRequest.addExtension(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_UPDATED_ON,
					new DateTimeType(order.getDateChanged()));
			}
		}
		if (order.getConcept() != null && Context.getLocale() != null) {
			ConceptName concept = order.getConcept().getShortNameInLocale(Context.getLocale());
			if(concept != null) {
				serviceRequest.addExtension(BahmniFhirConstants.FHIR_EXT_SERVICE_REQUEST_ORDER_SHORT_NAME, new StringType(concept.getName()));
			}
		}

		return serviceRequest;
	}
	
	@Override
	public Order toOpenmrsType(@Nonnull ServiceRequest resource) {
		serviceRequestValidator.validate(resource);
		
		Concept conceptBeingOrdered = conceptTranslator.toOpenmrsType(resource.getCode());
		Order order = new Order();
		//Set Constants
		order.setAction(Order.Action.NEW);
		order.setCareSetting(orderService.getCareSettingByName(CareSetting.CareSettingType.OUTPATIENT.toString()));
		OrderType orderType = orderService.getOrderTypeByConcept(conceptBeingOrdered);
		if (orderType == null) {
			orderType = dispositionOrderTypeResolver.resolve(conceptBeingOrdered);
		}
		order.setOrderType(orderType);
		
		order.setConcept(conceptBeingOrdered);
		order.setPatient(patientReferenceTranslator.toOpenmrsType(resource.getSubject()));
		order.setEncounter(encounterReferenceTranslator.toOpenmrsType(resource.getEncounter()));
		order.setOrderer(providerReferenceTranslator.toOpenmrsType(resource.getRequester()));
		order.setUrgency(serviceRequestPriorityTranslator.toOpenmrsType(resource.getPriority()));
		
		applyAdtSchedule(order, orderType, resource);
		applyNote(order, resource);
		applyPreviousOrder(order, resource);
		applyAttributeExtensions(order, resource);
		
		return order;
	}
	
	private void applyAdtSchedule(Order order, OrderType orderType, ServiceRequest resource) {
		boolean isAdtOrder = orderType != null
		        && dispositionOrderTypeResolver.getAdtOrderTypeName().equals(orderType.getName());
		if (isAdtOrder && resource.hasOccurrenceDateTimeType() && resource.getOccurrenceDateTimeType().hasValue()) {
			Date scheduledDate = resource.getOccurrenceDateTimeType().getValue();
			order.setScheduledDate(scheduledDate);
			order.setUrgency(Order.Urgency.ON_SCHEDULED_DATE);
			order.setAutoExpireDate(autoExpireDateFor(scheduledDate));
		}
	}
	
	private Date autoExpireDateFor(Date scheduledDate) {
		int windowDays = DEFAULT_VISIBILITY_WINDOW_DAYS;
		String configured = administrationService.getGlobalProperty(PROP_ADMIT_ORDER_VISIBILITY_WINDOW_DAYS);
		if (StringUtils.hasText(configured)) {
			try {
				windowDays = Integer.parseInt(configured.trim());
				if (windowDays < 1) {
					windowDays = DEFAULT_VISIBILITY_WINDOW_DAYS;
				}
			}
			catch (NumberFormatException e) {
				windowDays = DEFAULT_VISIBILITY_WINDOW_DAYS;
			}
		}
		return addDays(scheduledDate, windowDays);
	}
	
	private void applyNote(Order order, ServiceRequest resource) {
		if (resource.hasNote() && !resource.getNote().isEmpty()) {
			Annotation firstNote = resource.getNote().get(0);
			if (firstNote.hasText()) {
				order.setCommentToFulfiller(firstNote.getText());
			}
		}
	}
	
	// TODO: Handle cases for revise and renew orders
	private void applyPreviousOrder(Order order, ServiceRequest resource) {
		if (resource.hasBasedOn() && !resource.getBasedOn().isEmpty()) {
			List<Reference> basedOnReferences = resource.getBasedOn();
			if (basedOnReferences.size() > 1)
				throw new InvalidRequestException("Multiple basedOn reference is not allowed");
			Order previousOrder = bahmniOrderReferenceTranslator.toOpenmrsType(basedOnReferences.get(0));
			order.setPreviousOrder(previousOrder);
		}
		
		if (resource.hasReplaces()) {
			translateStopServiceRequest(order, resource);
		}
	}
	
	private void applyAttributeExtensions(Order order, ServiceRequest resource) {
		if (!resource.hasExtension()) {
			return;
		}
		Map<String, List<Extension>> attributeExtensions = resource.getExtension().stream()
		        .collect(Collectors.groupingBy(Extension::getUrl));
		for (Map.Entry<String, List<Extension>> entry : attributeExtensions.entrySet()) {
			extensionTranslator.getAttributeTranslator(entry.getKey())
			        .ifPresent(translator -> translator.toOpenmrsType(entry.getKey(), entry.getValue())
			                .forEach(order::addAttribute));
		}
	}
	
	private void translateStopServiceRequest(Order order, ServiceRequest resource) {
		if (resource.getReplaces().size() > 1) {
			throw new InvalidRequestException("Multiple replaces reference is not allowed");
		}
		Order priorOrder = bahmniOrderReferenceTranslator.toOpenmrsType(resource.getReplaces().get(0));
		if (priorOrder == null) {
			throw new InvalidRequestException("Unable to find the order referenced by replaces");
		}
		if (priorOrder instanceof DrugOrder) {
			throw new InvalidRequestException("Drug orders cannot be stopped through ServiceRequest");
		}
		
		order.setAction(Order.Action.DISCONTINUE);
		order.setPreviousOrder(priorOrder);
		// core validation requires a discontinuation to match the order it discontinues
		order.setConcept(priorOrder.getConcept());
		order.setOrderType(priorOrder.getOrderType());
		order.setCareSetting(priorOrder.getCareSetting());
		if (order.getOrderer() == null) {
			order.setOrderer(priorOrder.getOrderer());
		}
		translateCancellationReason(order, resource);
		
		// stop date sent by the client may fall before the encounter datetime and fail validation
		order.setDateActivated(new Date());
	}
	
	private void mapOrderReasonToFhir(Order order, ServiceRequest serviceRequest) {
		if (order.getOrderReason() != null) {
			CodeableConcept coded = conceptTranslator.toFhirResource(order.getOrderReason());
			if (coded != null) {
				serviceRequest.addReasonCode(coded);
			}
		} else if (order.getOrderReasonNonCoded() != null && !order.getOrderReasonNonCoded().isEmpty()) {
			serviceRequest.addReasonCode(new CodeableConcept().setText(order.getOrderReasonNonCoded()));
		}
	}
	
	private void translateCancellationReason(Order order, ServiceRequest resource) {
		CodeableConcept reason = resource.getReasonCodeFirstRep();
		if (reason.hasCoding()) {
			Concept reasonConcept = conceptTranslator.toOpenmrsType(reason);
			if (reasonConcept != null) {
				order.setOrderReason(reasonConcept);
				return;
			}
		}
		if (reason.hasText() && !reason.getText().trim().isEmpty()) {
			order.setOrderReasonNonCoded(reason.getText());
			return;
		}
		throw new InvalidRequestException("A cancellation reason is required to revoke a ServiceRequest");
	}
	
	private Reference createOrderReferenceInternal(Order order) {
		Reference reference = createOrderReference(order);
		if (reference == null) {
			reference = new Reference().setReference("ServiceRequest/" + order.getUuid()).setType("ServiceRequest");
		}
		return reference;
	}
	
	private Extension determineLabOrderConceptTypeExtension(Order order) {
		Extension labOrderConceptTypeExtension = new Extension();
		labOrderConceptTypeExtension.setUrl(BahmniFhirConstants.LAB_ORDER_CONCEPT_TYPE_EXTENSION_URL);
		Concept concept = order.getConcept();
		String orderConceptClassName = concept.getConceptClass().getName();
		if (orderConceptClassName.equals(BahmniFhirConstants.LAB_TEST_CONCEPT_CLASS)
		        || orderConceptClassName.equals(BahmniFhirConstants.TEST_CONCEPT_CLASS)) {
			labOrderConceptTypeExtension.setValue(new StringType("Test"));
			return labOrderConceptTypeExtension;
		} else if (orderConceptClassName.equals(BahmniFhirConstants.LABSET_CONCEPT_CLASS)) {
			labOrderConceptTypeExtension.setValue(new StringType("Panel"));
			return labOrderConceptTypeExtension;
		} else
			return null;
	}
}
