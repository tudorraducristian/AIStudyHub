import { describe, it, expect } from 'vitest'
import { pagesLabel, statusMeta } from './format.js'

describe('pagesLabel', () => {
  it('o pagina', () => expect(pagesLabel(1)).toBe('1 pagină'))
  it('mai multe', () => expect(pagesLabel(24)).toBe('24 de pagini'))
  it('intre 2 si 19, fara „de”', () => expect(pagesLabel(5)).toBe('5 pagini'))
})

// Starea documentului se arata cu iconita si text, nu doar cu culoare (spec design §6.1).
describe('statusMeta', () => {
  it('PROCESSING', () => expect(statusMeta('PROCESSING')).toEqual({ label: 'Se procesează', icon: 'loader', tone: 'neutral' }))
  it('READY', () => expect(statusMeta('READY')).toEqual({ label: 'Gata', icon: 'check', tone: 'neutral' }))
  it('FAILED', () => expect(statusMeta('FAILED')).toEqual({ label: 'Eșuat', icon: 'x', tone: 'error' }))
  it('necunoscut', () => expect(statusMeta('ALTCEVA')).toEqual({ label: 'ALTCEVA', icon: null, tone: 'neutral' }))
})
