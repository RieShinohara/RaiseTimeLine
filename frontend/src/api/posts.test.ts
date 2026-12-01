import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { createPost } from './posts'

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  fetchMock.mockReset()
  fetchMock.mockResolvedValue(new Response('{}', { status: 201 }))
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  vi.unstubAllGlobals()
})

test('画像があるときは、FormData で送り、Content-Type は自分で決めない', async () => {
  const image = new File(['dummy'], 'sample.png', { type: 'image/png' })

  await createPost('本文', image)

  const [url, init] = fetchMock.mock.calls[0]
  expect(url).toBe('/api/posts')
  const form = init?.body as FormData
  expect(form).toBeInstanceOf(FormData)
  expect(form.get('body')).toBe('本文')
  expect((form.get('image') as File).name).toBe('sample.png')
  expect(new Headers(init?.headers).has('Content-Type')).toBe(false)
})

test('画像がないときは、今までどおり JSON で送る', async () => {
  await createPost('本文')

  const [, init] = fetchMock.mock.calls[0]
  expect(init?.body).toBe('{"body":"本文"}')
  expect(new Headers(init?.headers).get('Content-Type')).toBe('application/json')
})
