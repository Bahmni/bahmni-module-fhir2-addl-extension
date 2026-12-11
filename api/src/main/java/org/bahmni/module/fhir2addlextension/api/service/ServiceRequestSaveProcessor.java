package org.bahmni.module.fhir2addlextension.api.service;

import org.openmrs.Order;

public interface ServiceRequestSaveProcessor {

	boolean supports(Order order);

	default void preSave(Order order) {
	}

	default void postSave(Order order) {
	}
}
