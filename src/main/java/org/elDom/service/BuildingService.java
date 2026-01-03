package org.elDom.service;

import org.elDom.entity.Building;

import java.util.List;

public interface BuildingService {
    Building createBuilding(long companyId, Building building);
    Building updateBuilding(long buildingId, Building patch);
    void deleteBuilding(long buildingId);

    List<Building> listByCompany(long companyId);
    List<Building> listByEmployee(long employeeId);
}
