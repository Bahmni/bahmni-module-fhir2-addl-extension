package org.bahmni.module.fhir2addlextension.api.validators.impl;

import ca.uhn.fhir.rest.server.exceptions.ForbiddenOperationException;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import lombok.AccessLevel;
import lombok.Setter;
import org.bahmni.module.fhir2addlextension.api.context.AppContext;
import org.bahmni.module.fhir2addlextension.api.model.DispositionInfo;
import org.bahmni.module.fhir2addlextension.api.service.DispositionOrderLifecycleService;
import org.bahmni.module.fhir2addlextension.api.service.DispositionOrderTypeResolver;
import org.bahmni.module.fhir2addlextension.api.validators.ServiceRequestValidator;
import org.hl7.fhir.r4.model.ServiceRequest;
import org.openmrs.Concept;
import org.openmrs.Encounter;
import org.openmrs.OrderType;
import org.openmrs.api.OrderService;
import org.openmrs.module.fhir2.api.translators.ConceptTranslator;
import org.openmrs.module.fhir2.api.translators.EncounterReferenceTranslator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Setter(value = AccessLevel.PACKAGE)
public class ServiceRequestValidatorImpl implements ServiceRequestValidator {
	
	private static final String ADD_ORDERS_PRIVILEGE = "Add Orders";
	
	@Autowired
	private ConceptTranslator conceptTranslator;
	
	@Autowired
	private OrderService orderService;
	
	@Autowired
	private DispositionOrderTypeResolver dispositionOrderTypeResolver;
	
	@Autowired
	private DispositionOrderLifecycleService dispositionOrderLifecycleService;
	
	@Autowired
	private EncounterReferenceTranslator<Encounter> encounterReferenceTranslator;
	
	@Autowired
	private AppContext appContext;
	
	@Override
	public void validate(ServiceRequest serviceRequest) {
		Concept conceptBeingOrdered = conceptTranslator.toOpenmrsType(serviceRequest.getCode());
		if (conceptBeingOrdered == null) {
			throw new InvalidRequestException("Invalid ServiceRequest code");
		}
		OrderType orderType = orderService.getOrderTypeByConcept(conceptBeingOrdered);
		if (orderType == null) {
			orderType = dispositionOrderTypeResolver.resolve(conceptBeingOrdered);
		}
		if (orderType == null) {
			throw new InvalidRequestException("Unable to determine order type for ServiceRequest");
		}
		DispositionInfo disposition = dispositionOrderTypeResolver.getDisposition(conceptBeingOrdered);
		if (disposition != null) {
			if (!appContext.getCurrentUser().hasPrivilege(ADD_ORDERS_PRIVILEGE)) {
				throw new ForbiddenOperationException("Requires '" + ADD_ORDERS_PRIVILEGE
				        + "' privilege to save a disposition order");
			}
			if (disposition.getRule() != null && disposition.getRule().isDuplicateChecked()
			        && dispositionOrderTypeResolver.getAdtOrderTypeName().equals(orderType.getName())) {
				rejectIfActiveOrderExists(serviceRequest, disposition);
			}
		}
	}
	
	private void rejectIfActiveOrderExists(ServiceRequest serviceRequest, DispositionInfo disposition) {
		if (!serviceRequest.hasEncounter()) {
			return;
		}
		Encounter encounter = encounterReferenceTranslator.toOpenmrsType(serviceRequest.getEncounter());
		if (encounter != null && dispositionOrderLifecycleService.hasActiveOrder(encounter, disposition)) {
			throw new InvalidRequestException("An active " + disposition.getLabel() + " order already exists for this visit");
		}
	}
}
