import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test, vi } from 'vitest'
import type { Post } from '../api/posts'
import PostCard from './PostCard'

// 編集・削除ボタンの名前（品質チェック F7）。サンプルは、すべて架空
function post(id: number, body: string, extra: Partial<Post> = {}): Post {
  return {
    id,
    body,
    createdAt: '2026-11-17T05:30:00Z',
    updatedAt: null,
    author: { id: 1, username: 'sample_user', displayName: 'サンプル', iconUrl: null },
    likeCount: 0,
    likedByMe: false,
    imageUrl: null,
    commentCount: 0,
    ...extra,
  }
}

test('コメント数が見え、読み上げでは、どの投稿の何件かが分かる', () => {
  render(<PostCard post={post(1, 'こんにちは', { commentCount: 3 })} />)
  expect(screen.getByRole('img', { name: 'サンプルの投稿「こんにちは」のコメント 3 件' })).toHaveTextContent('3')
})

test('コメントがないときは、0 と表示する', () => {
  render(<PostCard post={post(1, 'こんにちは')} />)
  expect(screen.getByRole('img', { name: 'サンプルの投稿「こんにちは」のコメント 0 件' })).toHaveTextContent('0')
})

test('編集・削除ボタンの名前に、どの投稿かが分かる情報（投稿者と本文の頭）が入る', () => {
  render(<PostCard post={post(1, 'こんにちは')} onEdit={vi.fn()} onDelete={vi.fn()} />)
  expect(screen.getByRole('button', { name: 'サンプルの投稿「こんにちは」を編集' })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'サンプルの投稿「こんにちは」を削除' })).toBeInTheDocument()
})

test('長い本文は、20 文字で切って「…」を付け、改行は空白 1 つにする', () => {
  const body = 'あ'.repeat(25)
  render(<PostCard post={post(2, `${body}\n\n二行目`)} onEdit={vi.fn()} />)
  expect(screen.getByRole('button', { name: `サンプルの投稿「${'あ'.repeat(20)}…」を編集` })).toBeInTheDocument()
  render(<PostCard post={post(3, '一行目\n二行目')} onEdit={vi.fn()} />)
  expect(screen.getByRole('button', { name: 'サンプルの投稿「一行目 二行目」を編集' })).toBeInTheDocument()
})

test('2 つの投稿のボタンは、名前で区別できる', () => {
  render(
    <>
      <PostCard post={post(1, '最初の投稿')} onEdit={vi.fn()} />
      <PostCard post={post(2, '次の投稿')} onEdit={vi.fn()} />
    </>,
  )
  const names = screen.getAllByRole('button').map((b) => b.getAttribute('aria-label'))
  expect(new Set(names).size).toBe(2)
})

test('onEdit・onDelete がなければ（他の人の投稿）、ボタンは出ない', () => {
  render(<PostCard post={post(1, '他の人の投稿')} />)
  expect(screen.queryByRole('button')).not.toBeInTheDocument()
})

// ここから：いいねのボタン（⑥-2）
// F13：名前は固定（数だけが変わる）。押した状態は、aria-pressed だけで伝える
test('いいねのボタン：押していないときは、名前に数が入り、押した状態ではない', () => {
  render(<PostCard post={post(1, 'こんにちは', { likeCount: 3 })} onToggleLike={vi.fn()} />)
  const button = screen.getByRole('button', { name: 'サンプルの投稿「こんにちは」にいいね（3 件）' })
  expect(button).toHaveAttribute('aria-pressed', 'false')
})

test('いいねのボタン：押した状態でも、名前の形は同じで、押した状態として伝わる', () => {
  render(<PostCard post={post(1, 'こんにちは', { likeCount: 4, likedByMe: true })} onToggleLike={vi.fn()} />)
  const button = screen.getByRole('button', { name: 'サンプルの投稿「こんにちは」にいいね（4 件）' })
  expect(button).toHaveAttribute('aria-pressed', 'true')
})

test('いいねの数は見えるが、単独では読み上げない（ボタンの名前に入っている）', () => {
  render(<PostCard post={post(1, 'こんにちは', { likeCount: 3 })} onToggleLike={vi.fn()} />)
  expect(screen.getByText('3')).toHaveAttribute('aria-hidden', 'true')
})

test('いいねのボタンを押すと、その投稿を渡して onToggleLike が呼ばれる', async () => {
  const onToggleLike = vi.fn()
  const target = post(7, '押す', { likeCount: 1 })
  render(<PostCard post={target} onToggleLike={onToggleLike} />)
  await userEvent.click(screen.getByRole('button', { name: /にいいね（1 件）$/ }))
  expect(onToggleLike).toHaveBeenCalledWith(target)
})

test('送信中（likePending）は、押しても何も起きないが、フォーカスは置ける', async () => {
  const onToggleLike = vi.fn()
  render(<PostCard post={post(1, '送信中')} onToggleLike={onToggleLike} likePending />)
  const button = screen.getByRole('button', { name: /にいいね（0 件）$/ })
  expect(button).toHaveAttribute('aria-disabled', 'true')
  // disabled にすると、フォーカスが外れるので、使わない
  expect(button).toBeEnabled()
  await userEvent.click(button)
  expect(button).toHaveFocus()
  expect(onToggleLike).not.toHaveBeenCalled()
})

test('2 つの投稿のいいねのボタンは、名前で区別できる', () => {
  render(
    <>
      <PostCard post={post(1, '最初の投稿')} onToggleLike={vi.fn()} />
      <PostCard post={post(2, '次の投稿')} onToggleLike={vi.fn()} />
    </>,
  )
  const names = screen.getAllByRole('button').map((b) => b.getAttribute('aria-label'))
  expect(new Set(names).size).toBe(2)
})

test('onOpenComments があると、コメント数が、詳細画面を開くボタンになる', async () => {
  const onOpenComments = vi.fn()
  const target = post(4, 'こんにちは', { commentCount: 2 })
  render(<PostCard post={target} onOpenComments={onOpenComments} />)
  await userEvent.click(screen.getByRole('button', { name: 'サンプルの投稿「こんにちは」のコメントを見る（2 件）' }))
  expect(onOpenComments).toHaveBeenCalledWith(target)
})

test('onOpenComments がなければ、コメント数はボタンにならない（詳細画面の中）', () => {
  render(<PostCard post={post(1, 'こんにちは', { commentCount: 2 })} />)
  expect(screen.queryByRole('button', { name: /のコメントを見る/ })).not.toBeInTheDocument()
})
