package org.bahmni.module.fhir2addlextension.api.service;

import org.openmrs.Order;
import org.springframework.core.Ordered;

public interface ServiceRequestSaveProcessor extends Ordered {

	boolean supports(Order order);

	default void preSave(Order order) {
	}

	default void postSave(Order order) {
	}

	@Override
	default int getOrder() {
		return Ordered.LOWEST_PRECEDENCE;
	}
}
