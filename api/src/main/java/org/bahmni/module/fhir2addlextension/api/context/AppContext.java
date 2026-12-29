package org.bahmni.module.fhir2addlextension.api.context;

import org.bahmni.module.fhir2addlextension.api.model.DispositionConfig;
import org.bahmni.module.fhir2addlextension.api.model.TelecomAttributeTypeMapping;
import org.openmrs.EncounterRole;
import org.openmrs.EncounterType;
import org.openmrs.User;

import java.util.List;
import java.util.Map;

public interface AppContext {
	
	User getCurrentUser();
	
	boolean hasPrivilege(String privilege);
	
	Map<String, String> getOrderTypeToLocationAttributeNameMap();
	
	Map<String, String> getOrderTypeToCategoryMap();
	
	EncounterType getEncounterType(String name);
	
	EncounterRole getLabEncounterRole();
	
	Map<String, String> getPractitionerAttributeIdentifierSystemMap();
	
	List<TelecomAttributeTypeMapping> getTelecomAttributeTypeMappings();
	
	DispositionConfig getDispositionConfig();
}
