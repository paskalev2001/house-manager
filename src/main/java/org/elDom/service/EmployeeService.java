package org.elDom.service;

import org.elDom.dao.EmployeeDao;
import org.elDom.entity.Employee;

import java.util.List;

public interface EmployeeService {
    Employee create(long companyId, Employee employee);
    Employee update(long employeeId, Employee patch);
    List<Employee> listByCompany(long companyId);
    List<Employee> listByCompanyOrderByBuildingsDesc(long companyId);
    List<EmployeeDao.EmployeeBuildingsRow> listByCompanyOrderByBuildingsCountDescER(long companyId);
    record EmployeeBuildingsRow(long employeeId, String firstName, String lastName, long buildingsCount) {}

    void deactivateAndReassign(long employeeId);
}
