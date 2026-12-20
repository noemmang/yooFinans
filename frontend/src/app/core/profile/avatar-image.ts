// Foto de perfil: cuadrado de 128 px en JPEG, que pesa unos pocos KB y cabe como texto en la base de datos
export const AVATAR_SIZE = 128;

// Tope de la data URL en caracteres; el mismo que impone el backend
export const AVATAR_MAX_LENGTH = 30_000;

// Calidades JPEG que se prueban de mayor a menor hasta que la imagen cabe en el tope
const JPEG_QUALITIES = [0.8, 0.6, 0.4];

// Calcula el cuadrado centrado de una imagen de ancho x alto: esquina superior izquierda y lado
export function squareCrop(width: number, height: number): { x: number; y: number; size: number } {
  const size = Math.min(width, height);
  return { x: Math.floor((width - size) / 2), y: Math.floor((height - size) / 2), size };
}

// Recorta el centro de la imagen, la reduce a 128x128 y devuelve una data URL JPEG; lanza INVALID_IMAGE si no es una imagen válida o no cabe en el tope
export async function resizeToAvatar(file: File): Promise<string> {
  if (!file.type.startsWith('image/')) {
    throw new Error('INVALID_IMAGE');
  }
  let bitmap: ImageBitmap;
  try {
    bitmap = await createImageBitmap(file);
  } catch {
    throw new Error('INVALID_IMAGE');
  }
  const canvas = document.createElement('canvas');
  canvas.width = AVATAR_SIZE;
  canvas.height = AVATAR_SIZE;
  const context = canvas.getContext('2d');
  if (!context) {
    bitmap.close();
    throw new Error('INVALID_IMAGE');
  }
  // El JPEG no tiene transparencia: se pinta un fondo blanco para que un PNG transparente no salga negro
  context.fillStyle = '#ffffff';
  context.fillRect(0, 0, AVATAR_SIZE, AVATAR_SIZE);
  const { x, y, size } = squareCrop(bitmap.width, bitmap.height);
  context.drawImage(bitmap, x, y, size, size, 0, 0, AVATAR_SIZE, AVATAR_SIZE);
  bitmap.close();
  for (const quality of JPEG_QUALITIES) {
    const dataUrl = canvas.toDataURL('image/jpeg', quality);
    if (dataUrl.length <= AVATAR_MAX_LENGTH) {
      return dataUrl;
    }
  }
  throw new Error('INVALID_IMAGE');
}
