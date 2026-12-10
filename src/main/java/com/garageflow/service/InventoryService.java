package com.garageflow.service;

import com.garageflow.database.DatabaseManager;
import com.garageflow.exception.ValidationException;
import com.garageflow.model.InventoryTransaction;
import com.garageflow.model.Part;
import com.garageflow.model.enums.MovementType;
import com.garageflow.observer.DataChangeNotifier;
import com.garageflow.repository.CrudRepository;
import com.garageflow.repository.InventoryTransactionRepository;
import com.garageflow.util.ValidationUtils;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

/**
 * Spare parts and stock. Every change of a quantity is written together with a stock movement in
 * one transaction, so the history always explains the current quantity.
 */
public class InventoryService extends AbstractService {
    public static final int MAX_QUANTITY = 100_000;
    private final CrudRepository<Part, Long> parts;
    private final InventoryTransactionRepository movements;

    public InventoryService(DatabaseManager db, DataChangeNotifier notifier, Clock clock,
            CrudRepository<Part, Long> parts, InventoryTransactionRepository movements) {
        super(db, notifier, clock);
        this.parts = parts;
        this.movements = movements;
    }

    public static void validate(Part part) {
        part.setName(ValidationUtils.required(part.getName(), "Part name", 100));
        part.setSku(ValidationUtils.required(part.getSku(), "SKU", 40).toUpperCase(java.util.Locale.ROOT));
        part.setDescription(ValidationUtils.optional(part.getDescription(), "Description", 300));
        part.setCategory(ValidationUtils.required(part.getCategory(), "Category", 50));
        part.setSupplier(ValidationUtils.optional(part.getSupplier(), "Supplier", 100));
        part.setPurchasePrice(ValidationUtils.money(part.getPurchasePrice(), "Purchase price"));
        part.setSellingPrice(ValidationUtils.money(part.getSellingPrice(), "Selling price"));
        ValidationUtils.range(part.getQuantity(), 0, MAX_QUANTITY, "Quantity in stock");
        ValidationUtils.range(part.getMinimumStock(), 0, MAX_QUANTITY, "Minimum stock level");
    }

    /**
     * Saves a part. A new part with an opening quantity gets a PURCHASE movement. When editing,
     * the stored quantity is kept: stock changes only through the stock operations.
     */
    public Part save(Part part) {
        validate(part);
        boolean duplicate = parts.findAll().stream()
                .anyMatch(other -> other.getSku().equalsIgnoreCase(part.getSku()) && !other.getId().equals(part.getId()));
        if (duplicate) {
            throw new ValidationException("Another part already uses SKU " + part.getSku() + ".");
        }
        db.inTransaction(() -> {
            if (part.isNew()) {
                int opening = part.getQuantity();
                part.setQuantity(0);
                parts.save(part);
                if (opening > 0) {
                    applyMovement(part, opening, MovementType.PURCHASE, null, "Opening stock");
                }
            } else {
                part.setQuantity(get(part.getId()).getQuantity());
                parts.save(part);
            }
            return null;
        });
        notifier.dataChanged();
        return part;
    }

    public Part get(Long id) {
        return require(parts, id, "part");
    }

    /** Adds delivered goods to stock. */
    public Part receiveStock(long partId, int quantity, String note) {
        return changeStock(partId, quantity, MovementType.PURCHASE, null, note);
    }

    /** Manual correction, for example after a stock count. Positive adds, negative removes. */
    public Part adjustStock(long partId, int delta, String note) {
        if (delta == 0) {
            throw new ValidationException("The adjustment cannot be zero.");
        }
        MovementType type = delta > 0 ? MovementType.ADJUSTMENT_IN : MovementType.ADJUSTMENT_OUT;
        return changeStock(partId, delta, type, null, note);
    }

    /** Takes parts out of stock for a repair order. Fails without changes when stock is too low. */
    public Part consumeForOrder(long partId, int quantity, long orderId, String orderNumber) {
        return changeStock(partId, -quantity, MovementType.USED_IN_ORDER, orderId, "Used in " + orderNumber);
    }

    /** Puts parts of a removed or cancelled order line back into stock. */
    public Part returnFromOrder(long partId, int quantity, long orderId, String orderNumber) {
        return changeStock(partId, quantity, MovementType.RETURNED_FROM_ORDER, orderId, "Returned from " + orderNumber);
    }

    private Part changeStock(long partId, int delta, MovementType type, Long orderId, String note) {
        if (Math.abs((long) delta) > MAX_QUANTITY) {
            throw new ValidationException("Quantity is too large.");
        }
        Part result = db.inTransaction(() -> {
            Part part = get(partId);
            applyMovement(part, delta, type, orderId, ValidationUtils.optional(note, "Note", 200));
            return part;
        });
        notifier.dataChanged();
        return result;
    }

    /** Must run inside a transaction: changes the part and logs the movement. */
    private void applyMovement(Part part, int delta, MovementType type, Long orderId, String note) {
        if (delta > 0) {
            part.increaseStock(delta);
        } else {
            part.decreaseStock(-delta);
        }
        parts.save(part);
        InventoryTransaction movement = new InventoryTransaction();
        movement.setPartId(part.getId());
        movement.setRepairOrderId(orderId);
        movement.setType(type);
        movement.setQuantityChange(delta);
        movement.setQuantityAfter(part.getQuantity());
        movement.setOccurredAt(now());
        movement.setNote(note);
        movements.save(movement);
    }

    public List<Part> findAll() {
        return parts.findAll();
    }

    public List<Part> findLowStock() {
        return parts.findAll().stream().filter(Part::isLowStock).toList();
    }

    public List<String> categories() {
        return parts.findAll().stream().map(Part::getCategory).distinct().sorted().toList();
    }

    public List<Part> search(String text, String category, boolean lowStockOnly) {
        String query = normalizeQuery(text);
        return parts.findAll().stream()
                .filter(p -> query.isEmpty() || contains(p.getName(), query) || contains(p.getSku(), query)
                        || contains(p.getSupplier(), query) || contains(p.getDescription(), query))
                .filter(p -> category == null || category.equals(p.getCategory()))
                .filter(p -> !lowStockOnly || p.isLowStock())
                .toList();
    }

    /** @return total value of stock on hand at purchase price */
    public BigDecimal inventoryValue() {
        return parts.findAll().stream().map(Part::stockValue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<InventoryTransaction> historyOf(long partId) {
        return movements.findByPart(partId);
    }

    public List<InventoryTransaction> fullHistory() {
        return movements.findAll();
    }
}
