import { describe, expect, it } from 'vitest';
import { squareCrop } from './avatar-image';

// Cubre el recorte cuadrado centrado; el dibujo en canvas se prueba a mano en el navegador
describe('squareCrop', () => {
  it('crops the center of a landscape image', () => {
    expect(squareCrop(400, 200)).toEqual({ x: 100, y: 0, size: 200 });
  });

  it('crops the center of a portrait image', () => {
    expect(squareCrop(200, 400)).toEqual({ x: 0, y: 100, size: 200 });
  });

  it('keeps a square image whole', () => {
    expect(squareCrop(300, 300)).toEqual({ x: 0, y: 0, size: 300 });
  });

  it('rounds the offset down when the difference is odd', () => {
    expect(squareCrop(201, 100)).toEqual({ x: 50, y: 0, size: 100 });
  });
});
