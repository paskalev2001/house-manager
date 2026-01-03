package org.elDom.service;

import org.elDom.entity.Resident;

import java.util.List;

public interface ResidentService {
    Resident create(long apartmentId, Resident resident);

    Resident update(long residentId, Resident patch);

    List<Resident> listByBuildingOrderByName(long buildingId);

    List<Resident> listByBuildingOrderByAge(long buildingId);

    void delete(long residentId);
}
