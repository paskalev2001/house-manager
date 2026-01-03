package org.elDom.ui;

public class MenuPrinter {

    public void printMain() {
        System.out.println("\n House E-MANAGER: ");
        System.out.println("1) Companies");
        System.out.println("2) Employees");
        System.out.println("3) Buildings");
        System.out.println("4) Apartments/Residents");
        System.out.println("5) Payments");
        System.out.println("6) Reports");
        System.out.println("7) Taxes");
        System.out.println("8) Accounting");
        System.out.println("0) Exit");
    }

    public void printCompanies() {
        System.out.println("\n COMPANIES");
        System.out.println("1) Create Company");
        System.out.println("2) List Companies");
        System.out.println("3) Edit Company");
        System.out.println("4) Delete Company");
        System.out.println("0) Back");
    }

    public void printPayments() {
        System.out.println("\n PAYMENTS");
        System.out.println("1) Input a Payment");
        System.out.println("2) Find payment by apartment & period");
        System.out.println("0) Back");
    }

    public void printBuildings() {
        System.out.println("\n BUILDINGS");
        System.out.println("1) Create building (auto-assign employee)");
        System.out.println("2) List buildings by company");
        System.out.println("3) Edit building");
        System.out.println("4) Delete building");
        System.out.println("0) Back");
    }

    public void printEmployees() {
        System.out.println("\n EMPLOYEES");
        System.out.println("1) Create employee");
        System.out.println("2) List employees by company (by name)");
        System.out.println("3) List employees by company (by buildings count DESC)");
        System.out.println("4) Edit employee");
        System.out.println("5) Deactivate employee (reassign buildings)");
        System.out.println("0) Back");
    }

    public void printApartmentsResidents() {
        System.out.println("\n APARTMENTS / RESIDENTS");
        System.out.println("1) Apartments");
        System.out.println("2) Residents");
        System.out.println("0) Back");
    }

    public void printApartments() {
        System.out.println("\n APARTMENTS");
        System.out.println("1) Create apartment");
        System.out.println("2) List apartments by building");
        System.out.println("3) Edit apartment");
        System.out.println("4) Delete apartment");
        System.out.println("0) Back");
    }

    public void printResidents() {
        System.out.println("\n RESIDENTS");
        System.out.println("1) Create resident");
        System.out.println("2) List residents by building (by name)");
        System.out.println("3) List residents by building (by age)");
        System.out.println("4) Edit resident");
        System.out.println("5) Delete resident");
        System.out.println("0) Back");
    }

    public void printTaxes() {
        System.out.println("\n TAXES");
        System.out.println("1) Show active tax for company");
        System.out.println("2) Add new tax for company");
        System.out.println("3) Edit existing tax (by taxId)");
        System.out.println("0) Back");
    }

    public void printAccounting() {
        System.out.println("\n ACCOUNTING");
        System.out.println("1) Companies by revenue (PAID) for period");
        System.out.println("2) Due amounts (company/building/employee)");
        System.out.println("3) Paid amounts (company/building/employee)");
        System.out.println("4) Detailed: Buildings by employee (company)");
        System.out.println("5) Detailed: Apartments in building");
        System.out.println("6) Detailed: Residents in building");
        System.out.println("7) Employees by name (company)");
        System.out.println("8) Employees by buildings count DESC (company)");
        System.out.println("9) Residents by name (building)");
        System.out.println("10) Residents by age (building)");
        System.out.println("0) Back");
    }

}
