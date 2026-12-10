package com.garageflow.service;

import com.garageflow.config.AppConfig;
import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.BusinessRuleException;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.Appointment;
import com.garageflow.model.Customer;
import com.garageflow.model.Employee;
import com.garageflow.model.Vehicle;
import com.garageflow.model.enums.AppointmentStatus;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.AppointmentRepository;
import com.garageflow.repository.CrudRepository;
import com.garageflow.util.ValidationUtils;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Scheduling rules: working hours, valid slots and no overlapping appointments per mechanic. */
public class AppointmentService extends AbstractService {
    private static final int MIN_MINUTES = 15;
    private static final int MAX_MINUTES = 480;
    private final AppointmentRepository appointments;
    private final CrudRepository<Customer, Long> customers;
    private final CrudRepository<Vehicle, Long> vehicles;
    private final CrudRepository<Employee, Long> employees;

    public AppointmentService(DatabaseManager db, DataChangeNotifier notifier, Clock clock,
            AppointmentRepository appointments, CrudRepository<Customer, Long> customers,
            CrudRepository<Vehicle, Long> vehicles, CrudRepository<Employee, Long> employees) {
        super(db, notifier, clock);
        this.appointments = appointments;
        this.customers = customers;
        this.vehicles = vehicles;
        this.employees = employees;
    }

    /**
     * Finds an appointment in the list that overlaps the candidate. Cancelled and completed
     * appointments and the candidate itself are ignored.
     */
    public static Optional<Appointment> findConflict(Appointment candidate, List<Appointment> existing) {
        return existing.stream()
                .filter(other -> other.getStatus() == AppointmentStatus.SCHEDULED
                        || other.getStatus() == AppointmentStatus.CONFIRMED)
                .filter(other -> other.getId() == null || !other.getId().equals(candidate.getId()))
                .filter(candidate::overlaps)
                .findFirst();
    }

    public Appointment save(Appointment appointment) {
        Appointment saved = db.inTransaction(() -> {
            if (appointment.getStatus() == null) {
                appointment.setStatus(AppointmentStatus.SCHEDULED);
            }
            validate(appointment);
            if (!appointment.isNew()) {
                Appointment stored = get(appointment.getId());
                if (stored.getStatus() != appointment.getStatus()
                        && !stored.getStatus().nextStatuses().contains(appointment.getStatus())) {
                    throw new BusinessRuleException("An appointment cannot move from " + stored.getStatus().label()
                            + " to " + appointment.getStatus().label() + ".");
                }
            }
            checkConflict(appointment);
            return appointments.save(appointment);
        });
        notifier.dataChanged();
        return saved;
    }

    public Appointment changeStatus(long id, AppointmentStatus target) {
        Appointment appointment = get(id);
        if (!appointment.getStatus().nextStatuses().contains(target)) {
            throw new BusinessRuleException("An appointment cannot move from " + appointment.getStatus().label()
                    + " to " + target.label() + ".");
        }
        appointment.setStatus(target);
        return save(appointment);
    }

    private void validate(Appointment a) {
        ValidationUtils.selected(a.getCustomerId(), "a customer");
        ValidationUtils.selected(a.getVehicleId(), "a vehicle");
        ValidationUtils.selected(a.getMechanicId(), "a mechanic");
        ValidationUtils.selected(a.getStart(), "the date and time");
        a.setReason(ValidationUtils.required(a.getReason(), "Reason", 200));
        ValidationUtils.range(a.getDurationMinutes(), MIN_MINUTES, MAX_MINUTES, "Duration (minutes)");
        customers.findById(a.getCustomerId()).orElseThrow(() -> new ValidationException("The customer does not exist."));
        Vehicle vehicle = vehicles.findById(a.getVehicleId())
                .orElseThrow(() -> new ValidationException("The vehicle does not exist."));
        if (!vehicle.getCustomerId().equals(a.getCustomerId())) {
            throw new ValidationException("The selected vehicle does not belong to the selected customer.");
        }
        Employee mechanic = employees.findById(a.getMechanicId())
                .orElseThrow(() -> new ValidationException("The mechanic does not exist."));
        if (!mechanic.canPerformRepairs()) {
            throw new ValidationException(mechanic.getFullName() + " cannot be assigned appointments.");
        }
        boolean open = a.getStatus() == AppointmentStatus.SCHEDULED || a.getStatus() == AppointmentStatus.CONFIRMED;
        if (open && !mechanic.isActive()) {
            throw new ValidationException(mechanic.getFullName() + " is deactivated and cannot take appointments.");
        }
        if (open && a.getStart().isBefore(now())) {
            throw new ValidationException("An open appointment cannot start in the past.");
        }
        LocalDateTime end = a.getEnd();
        if (!end.toLocalDate().equals(a.getStart().toLocalDate())
                || a.getStart().toLocalTime().isBefore(AppConfig.OPENING_TIME)
                || end.toLocalTime().isAfter(AppConfig.CLOSING_TIME) && !end.toLocalTime().equals(java.time.LocalTime.MIDNIGHT)) {
            throw new ValidationException("The appointment must fit into working hours ("
                    + AppConfig.OPENING_TIME + " - " + AppConfig.CLOSING_TIME + ") on one day.");
        }
    }

    private void checkConflict(Appointment candidate) {
        if (candidate.getStatus() == AppointmentStatus.COMPLETED || candidate.getStatus() == AppointmentStatus.CANCELLED) {
            return;
        }
        List<Appointment> nearby = appointments.findByMechanicStartingBetween(candidate.getMechanicId(),
                candidate.getStart().minusMinutes(MAX_MINUTES), candidate.getEnd());
        findConflict(candidate, nearby).ifPresent(other -> {
            throw new BusinessRuleException("The mechanic already has an appointment from "
                    + other.getStart().toLocalTime() + " to " + other.getEnd().toLocalTime() + " ("
                    + other.getCustomerName() + ").");
        });
    }

    public Appointment get(Long id) {
        return require(appointments, id, "appointment");
    }

    public List<Appointment> findAll() {
        return appointments.findAll();
    }

    public List<Appointment> todays() {
        LocalDate today = today();
        return appointments.findStartingBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay()).stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED).toList();
    }

    /** @return open appointments from now on */
    public List<Appointment> upcoming() {
        LocalDateTime now = now();
        return appointments.findStartingBetween(now, now.plusYears(5)).stream()
                .filter(a -> a.getStatus() == AppointmentStatus.SCHEDULED || a.getStatus() == AppointmentStatus.CONFIRMED)
                .toList();
    }

    public List<Appointment> search(String text, AppointmentStatus status, LocalDate day) {
        String query = normalizeQuery(text);
        return appointments.findAll().stream()
                .filter(a -> query.isEmpty() || contains(a.getCustomerName(), query) || contains(a.getVehicleLabel(), query)
                        || contains(a.getMechanicName(), query) || contains(a.getReason(), query))
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> day == null || a.getStart().toLocalDate().equals(day))
                .toList();
    }
}
