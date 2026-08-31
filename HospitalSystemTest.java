package medicarehospital;

import java.util.List;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests for patient CRUD operations, bed management, validation,
 * boundary conditions and sorting.
 */
public class HospitalSystemTest {

    private HospitalSystem hospital;

    @Before
    public void setUp() {
        hospital = new HospitalSystem();
    }

    private Patient createOutpatient(String id, String firstName, String lastName) {
        return new Patient(id, firstName, lastName, 30, "Male", "Flu",
                PatientCategory.OUTPATIENT);
    }

    private Inpatient createInpatient(String id) {
        return new Inpatient(id, "First" + id, "Last" + id, 40,
                "Female", "Observation", "NONE", "NONE");
    }

    @Test
    public void testRegisterPatient() {
        Patient patient = createOutpatient("P001", "John", "Smith");

        assertTrue(hospital.registerPatient(patient));
        assertEquals(1, hospital.getTotalPatients());
        assertSame(patient, hospital.searchPatient("P001"));
    }

    @Test
    public void testSearchPatientIsCaseInsensitive() {
        hospital.registerPatient(createOutpatient("P002", "Mary", "Jones"));

        Patient found = hospital.searchPatient("p002");

        assertNotNull(found);
        assertEquals("Mary", found.getFirstName());
        assertEquals("Jones", found.getLastName());
    }

    @Test
    public void testUpdatePatientDetails() {
        hospital.registerPatient(createOutpatient("P003", "Peter", "Brown"));

        boolean updated = hospital.updatePatient("P003", "Peter", "Wilson",
                31, "Male", "Migraine", PatientCategory.EMERGENCY);

        assertTrue(updated);
        Patient patient = hospital.searchPatient("P003");
        assertEquals("Wilson", patient.getLastName());
        assertEquals(31, patient.getAge());
        assertEquals("Migraine", patient.getMedicalCondition());
        assertEquals(PatientCategory.EMERGENCY, patient.getCategory());
    }

    @Test
    public void testUpdateCategoryToInpatientCreatesCorrectSubclass() {
        hospital.registerPatient(createOutpatient("P004", "Alice", "Taylor"));

        assertTrue(hospital.updatePatient("P004", "Alice", "Taylor", 30,
                "Female", "Surgery", PatientCategory.INPATIENT));

        Patient updated = hospital.searchPatient("P004");
        assertTrue(updated instanceof Inpatient);
        assertEquals(PatientCategory.INPATIENT, updated.getCategory());
        assertEquals("NONE", ((Inpatient) updated).getBedNumber());
    }

    @Test
    public void testDeletePatient() {
        hospital.registerPatient(createOutpatient("P005", "David", "Green"));

        assertTrue(hospital.deletePatient("P005"));
        assertNull(hospital.searchPatient("P005"));
        assertEquals(0, hospital.getTotalPatients());
    }

    @Test
    public void testAllocateBed() {
        Inpatient patient = createInpatient("P006");
        hospital.registerPatient(patient);

        assertTrue(hospital.allocateBed("P006", "B01"));
        assertTrue(hospital.isBedOccupied("B01"));
        assertEquals("B01", patient.getBedNumber());
        assertEquals("W01", patient.getWardNumber());
        assertEquals(1, hospital.getOccupiedBedCount());
    }

    @Test
    public void testReleaseBed() {
        Inpatient patient = createInpatient("P007");
        hospital.registerPatient(patient);
        hospital.allocateBed("P007", "B02");

        assertTrue(hospital.releaseBed("P007"));
        assertFalse(hospital.isBedOccupied("B02"));
        assertEquals("NONE", patient.getBedNumber());
        assertEquals("NONE", patient.getWardNumber());
        assertEquals(0, hospital.getOccupiedBedCount());
    }

    @Test
    public void testPreventDuplicatePatientIds() {
        Patient first = createOutpatient("P008", "Tom", "Green");
        Patient duplicate = createOutpatient("P008", "James", "Black");

        assertTrue(hospital.registerPatient(first));
        assertFalse(hospital.registerPatient(duplicate));
        assertEquals(1, hospital.getTotalPatients());
    }

    @Test
    public void testPreventAllocatingOccupiedBed() {
        hospital.registerPatient(createInpatient("P009"));
        hospital.registerPatient(createInpatient("P010"));

        assertTrue(hospital.allocateBed("P009", "B03"));
        assertFalse(hospital.allocateBed("P010", "B03"));
        assertEquals(1, hospital.getOccupiedBedCount());
    }

    @Test
    public void testPreventPatientFromOccupyingTwoBeds() {
        hospital.registerPatient(createInpatient("P011"));

        assertTrue(hospital.allocateBed("P011", "B04"));
        assertFalse(hospital.allocateBed("P011", "B05"));
        assertTrue(hospital.isBedOccupied("B04"));
        assertFalse(hospital.isBedOccupied("B05"));
    }

    @Test
    public void testOutpatientCannotReceiveBed() {
        hospital.registerPatient(createOutpatient("P012", "Neo", "Mokoena"));

        assertFalse(hospital.allocateBed("P012", "B05"));
        assertFalse(hospital.isBedOccupied("B05"));
    }

    @Test
    public void testInvalidBedNumberIsRejected() {
        hospital.registerPatient(createInpatient("P013"));

        assertFalse(hospital.allocateBed("P013", "B21"));
        assertFalse(hospital.allocateBed("P013", "INVALID"));
        assertEquals(0, hospital.getOccupiedBedCount());
    }

    @Test
    public void testPreventAllocationWhenAllBedsAreOccupied() {
        for (int number = 1; number <= HospitalSystem.TOTAL_BEDS; number++) {
            String patientId = String.format("P%03d", 100 + number);
            String bedNumber = String.format("B%02d", number);
            hospital.registerPatient(createInpatient(patientId));
            assertTrue(hospital.allocateBed(patientId, bedNumber));
        }

        assertTrue(hospital.areAllBedsOccupied());
        assertEquals(20, hospital.getOccupiedBedCount());
        assertEquals(0, hospital.getAvailableBedCount());

        hospital.registerPatient(createInpatient("P999"));
        assertFalse(hospital.allocateBed("P999", "B01"));
    }

    @Test
    public void testDeleteInpatientReleasesOccupiedBed() {
        hospital.registerPatient(createInpatient("P014"));
        hospital.allocateBed("P014", "B20");

        assertTrue(hospital.deletePatient("P014"));
        assertFalse(hospital.isBedOccupied("B20"));
        assertEquals(20, hospital.getAvailableBedCount());
    }

    @Test
    public void testSortPatientsBySurnameAndPatientId() {
        hospital.registerPatient(createOutpatient("P003", "John", "Zulu"));
        hospital.registerPatient(createOutpatient("P001", "Mary", "Adams"));
        hospital.registerPatient(createOutpatient("P002", "Peter", "Brown"));

        List<Patient> bySurname = hospital.sortBySurname();
        assertEquals("Adams", bySurname.get(0).getLastName());
        assertEquals("Brown", bySurname.get(1).getLastName());
        assertEquals("Zulu", bySurname.get(2).getLastName());

        List<Patient> byId = hospital.sortByPatientId();
        assertEquals("P001", byId.get(0).getPatientId());
        assertEquals("P002", byId.get(1).getPatientId());
        assertEquals("P003", byId.get(2).getPatientId());
    }
}
