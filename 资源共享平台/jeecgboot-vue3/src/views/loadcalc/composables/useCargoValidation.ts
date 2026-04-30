export function useCargoValidation() {
  function validate(cargo: any): string[] {
    const errors: string[] = []
    if (!cargo.name || cargo.name.trim() === '') errors.push('Name is required')
    if (cargo.quantity <= 0) errors.push('Quantity must be > 0')
    if (cargo.weightPerPiece <= 0) errors.push('Weight must be > 0')
    if (cargo.dimensions?.length <= 0) errors.push('Length must be > 0')
    if (cargo.dimensions?.width <= 0) errors.push('Width must be > 0')
    if (cargo.dimensions?.height <= 0) errors.push('Height must be > 0')
    return errors
  }

  return { validate }
}
