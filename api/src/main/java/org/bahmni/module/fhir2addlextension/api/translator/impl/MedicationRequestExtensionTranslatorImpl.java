package org.bahmni.module.fhir2addlextension.api.translator.impl;

import org.bahmni.module.fhir2addlextension.api.translator.MedicationRequestAttributeTranslator;
import org.bahmni.module.fhir2addlextension.api.translator.MedicationRequestExtensionTranslator;
import org.openmrs.OrderAttribute;
import org.openmrs.OrderAttributeType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class MedicationRequestExtensionTranslatorImpl extends BaseAttributeTranslatorRegistry<OrderAttribute, OrderAttributeType, MedicationRequestAttributeTranslator> implements MedicationRequestExtensionTranslator {
	
	@Autowired
	public MedicationRequestExtensionTranslatorImpl(MedicationRequestAttributeTranslatorImpl defaultAttributeTranslator) {
		super(defaultAttributeTranslator);
	}
}
