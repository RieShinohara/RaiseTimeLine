import { act, renderHook, waitFor } from '@testing-library/react'
import { beforeEach, expect, test, vi } from 'vitest'
import { likePost, unlikePost, type LikeState, type Post } from '../api/posts'
import { useLikeToggle } from './useLikeToggle'

// 通信（サーバーへの送信）は、代役にする。サーバーのテストで、Mapper を代役にしたのと同じ考え方
vi.mock('../api/posts', () => ({ likePost: vi.fn(), unlikePost: vi.fn() }))

const likePostMock = vi.mocked(likePost)
const unlikePostMock = vi.mocked(unlikePost)

// サンプルは、すべて架空
const AUTHOR = { id: 2, username: 'post_user', displayName: '投稿者', iconUrl: null }
const POST: Post = {
  id: 10,
  body: 'いいねのテスト用の投稿',
  createdAt: '2026-11-18T05:30:00Z',
  updatedAt: null,
  author: AUTHOR,
  likeCount: 3,
  commentCount: 0,
  likedByMe: false,
  imageUrl: null,
}

beforeEach(() => {
  likePostMock.mockReset()
  unlikePostMock.mockReset()
})

test('押していない投稿を押すと、いいねを送り、サーバーが返した数と状態で画面を直す', async () => {
  likePostMock.mockResolvedValue({ likeCount: 4, liked: true })
  const patch = vi.fn()
  const { result } = renderHook(() => useLikeToggle(patch))

  await act(() => result.current.toggle(POST))

  expect(likePostMock).toHaveBeenCalledWith(10)
  expect(unlikePostMock).not.toHaveBeenCalled()
  expect(patch).toHaveBeenCalledWith(10, { likeCount: 4, likedByMe: true })
  expect(result.current.error).toBeNull()
})

test('押している投稿を押すと、いいねを取り消す', async () => {
  unlikePostMock.mockResolvedValue({ likeCount: 2, liked: false })
  const patch = vi.fn()
  const { result } = renderHook(() => useLikeToggle(patch))

  await act(() => result.current.toggle({ ...POST, likedByMe: true }))

  expect(unlikePostMock).toHaveBeenCalledWith(10)
  expect(likePostMock).not.toHaveBeenCalled()
  expect(patch).toHaveBeenCalledWith(10, { likeCount: 2, likedByMe: false })
})

// LIKE-3：失敗したときに先に数を変えていると、嘘の数が見える。失敗したら、画面は変えない
test('失敗したら、画面を直さず、理由を出す。消すと、理由はなくなる', async () => {
  likePostMock.mockRejectedValue(new Error('通信できません'))
  const patch = vi.fn()
  const { result } = renderHook(() => useLikeToggle(patch))

  await act(() => result.current.toggle(POST))

  expect(patch).not.toHaveBeenCalled()
  expect(result.current.error).toBe('うまくいきませんでした（通信できません）')
  // 失敗のあとも、送信中の印は残らない（残ると、その投稿のボタンが押せなくなる）
  expect(result.current.pendingIds.size).toBe(0)

  act(() => result.current.clearError())

  expect(result.current.error).toBeNull()
})

test('Error 以外が投げられたときは、決まった文言にする', async () => {
  likePostMock.mockRejectedValue('文字列が投げられた')
  const { result } = renderHook(() => useLikeToggle(vi.fn()))

  await act(() => result.current.toggle(POST))

  expect(result.current.error).toBe('うまくいきませんでした（エラーが起きました）')
})

// 連打：返事が来るまで、同じ投稿は 1 回だけ送る。返事が来たら、また押せる
test('返事を待つ間は、同じ投稿を連打しても 1 回だけ送り、終わると送信中でなくなる', async () => {
  let answer: (state: LikeState) => void = () => {}
  likePostMock.mockReturnValue(
    new Promise<LikeState>((resolve) => {
      answer = resolve
    }),
  )
  const patch = vi.fn()
  const { result } = renderHook(() => useLikeToggle(patch))

  // 2 回続けて押す（1 回目の返事は、まだ来ていない）
  act(() => {
    void result.current.toggle(POST)
    void result.current.toggle(POST)
  })

  expect(likePostMock).toHaveBeenCalledTimes(1)
  expect(result.current.pendingIds.has(10)).toBe(true)

  // 返事が来る
  await act(async () => answer({ likeCount: 4, liked: true }))
  await waitFor(() => expect(result.current.pendingIds.has(10)).toBe(false))
  expect(patch).toHaveBeenCalledTimes(1)

  // 終わったあとは、また押せる
  likePostMock.mockResolvedValue({ likeCount: 5, liked: true })
  await act(() => result.current.toggle(POST))
  expect(likePostMock).toHaveBeenCalledTimes(2)
})

test('別の投稿なら、送信中でも、押せる', async () => {
  likePostMock.mockReturnValue(new Promise<LikeState>(() => {}))
  const { result } = renderHook(() => useLikeToggle(vi.fn()))

  act(() => {
    void result.current.toggle(POST)
    void result.current.toggle({ ...POST, id: 11 })
  })

  expect(likePostMock).toHaveBeenCalledTimes(2)
  expect([...result.current.pendingIds].sort()).toEqual([10, 11])
})
