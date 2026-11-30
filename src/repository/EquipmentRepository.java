package repository;
import model.Equipment;

public class EquipmentRepository extends BaseRepository<Equipment> {
    public EquipmentRepository() { super("equipment.txt"); }

    @Override
    protected Equipment fromFields(String[] f) { return Equipment.fromFields(f); }
    
}
