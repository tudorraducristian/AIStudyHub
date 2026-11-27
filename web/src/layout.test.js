import { describe, it, expect } from 'vitest'
import { courseScore, recentCourses, searchRoute, isSearchShortcut } from './layout.js'

describe('courseScore', () => {
  const progress = [{ courseId: 1, courseName: 'SCD', attemptCount: 3, averagePercent: 82 }]
  it('cursul cu incercari', () => expect(courseScore(progress, 1)).toEqual({ averagePercent: 82, attemptCount: 3 }))
  it('cursul lipsa', () => expect(courseScore(progress, 2)).toBeNull())
  it('fara incercari', () => expect(courseScore([{ courseId: 1, attemptCount: 0, averagePercent: 50 }], 1)).toBeNull())
  it('media null', () => expect(courseScore([{ courseId: 1, attemptCount: 2, averagePercent: null }], 1)).toBeNull())
})

const course = (id, createdAt) => ({ id, name: `Curs ${id}`, createdAt })

describe('recentCourses', () => {
  it('intoarce cele mai noi 3, cel mai nou primul', () => {
    const list = [
      course(1, '2026-11-01T10:00:00'),
      course(2, '2026-11-05T10:00:00'),
      course(3, '2026-11-03T10:00:00'),
      course(4, '2026-11-09T10:00:00'),
      course(5, '2026-11-02T10:00:00')
    ]
    expect(recentCourses(list).map(c => c.id)).toEqual([4, 2, 3])
  })

  it('din 2 cursuri intoarce 2', () => {
    expect(recentCourses([course(1, '2026-11-01T10:00:00'), course(2, '2026-11-02T10:00:00')]).map(c => c.id)).toEqual([2, 1])
  })

  it('nu schimba ordinea listei primite', () => {
    const list = [course(1, '2026-11-01T10:00:00'), course(2, '2026-11-05T10:00:00')]
    recentCourses(list)
    expect(list.map(c => c.id)).toEqual([1, 2])
  })
})

describe('searchRoute', () => {
  it('taie spatiile si pune textul in query', () => {
    expect(searchRoute('  scd ')).toEqual({ path: '/courses', query: { search: 'scd' } })
  })

  it('textul gol, doar spatii sau null duce la /courses fara query', () => {
    expect(searchRoute('')).toEqual({ path: '/courses' })
    expect(searchRoute('   ')).toEqual({ path: '/courses' })
    expect(searchRoute(null)).toEqual({ path: '/courses' })
  })
})

describe('isSearchShortcut', () => {
  it('Ctrl+K pe pagina', () => {
    expect(isSearchShortcut({ key: 'k', ctrlKey: true, target: { tagName: 'DIV' } })).toBe(true)
  })

  it('Cmd+K, cu K mare', () => {
    expect(isSearchShortcut({ key: 'K', metaKey: true, target: { tagName: 'BODY' } })).toBe(true)
  })

  it('nu fura focusul din campul de chat', () => {
    expect(isSearchShortcut({ key: 'k', ctrlKey: true, target: { tagName: 'TEXTAREA' } })).toBe(false)
    expect(isSearchShortcut({ key: 'k', ctrlKey: true, target: { tagName: 'INPUT' } })).toBe(false)
    expect(isSearchShortcut({ key: 'k', ctrlKey: true, target: { tagName: 'DIV', isContentEditable: true } })).toBe(false)
  })

  it('K fara Ctrl nu e scurtatura', () => {
    expect(isSearchShortcut({ key: 'k', ctrlKey: false, target: { tagName: 'DIV' } })).toBe(false)
  })
})
