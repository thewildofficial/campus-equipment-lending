package edu.sst.campusequipmentlending.exception;

public class EquipmentItemNotFoundException extends RuntimeException {

    public EquipmentItemNotFoundException(Long id) {
        super("Equipment item not found with id " + id);
    }
}
