package org.elDom.service;

import org.elDom.entity.Apartment;

import java.util.List;

public interface ApartmentService {
    Apartment create(long buildingId, Apartment apartment);
    Apartment update(long apartmentId, Apartment patch);
    List<Apartment> listByBuilding(long buildingId);
    void delete(long apartmentId);
}
