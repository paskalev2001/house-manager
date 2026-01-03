package org.elDom.dao;

import org.elDom.entity.Employee;

import java.util.List;

public interface EmployeeDao extends GenericDao<Employee, Long> {

    List<Employee> findByCompanyOrderByName(Long companyId);

    List<Employee> findByCompanyOrderByBuildingsCountDesc(Long companyId);
    List<EmployeeBuildingsRow> findByCompanyOrderByBuildingsCountDescER(long companyId);
    List<Employee> findByCompanyOrderByBuildingsCountAsc(Long companyId);

    long countBuildings(Long employeeId);

    List<Employee> searchByName(Long companyId, String text);

    record EmployeeBuildingsRow(long employeeId, String firstName, String lastName, long buildingsCount) {}
}
