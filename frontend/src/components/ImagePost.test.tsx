import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { beforeEach, expect, test, vi } from 'vitest'
import { createPost, type Post } from '../api/posts'
import { MAX_IMAGE_BYTES } from './ImagePicker'
import PostCard from './PostCard'
import PostComposerDialog from './PostComposerDialog'

vi.mock('../api/posts', () => ({ createPost: vi.fn(), updatePost: vi.fn() }))

const createPostMock = vi.mocked(createPost)

// サンプルは、すべて架空。画像は、テストの中で作る
const POST: Post = {
  id: 7,
  body: '画像のある投稿',
  createdAt: '2026-12-01T05:30:00Z',
  updatedAt: null,
  author: { id: 1, username: 'demo_user', displayName: 'デモ', iconUrl: null },
  likeCount: 0,
  commentCount: 0,
  likedByMe: false,
  imageUrl: 'https://images.example/posts/sample.png',
}

const png = new File(['dummy'], 'sample.png', { type: 'image/png' })

beforeEach(() => {
  createPostMock.mockReset()
  createPostMock.mockResolvedValue(POST)
  // jsdom には、仮の URL を作る機能がないので、代役を置く
  URL.createObjectURL = vi.fn(() => 'blob:preview')
  URL.revokeObjectURL = vi.fn()
})

function Harness() {
  const [open, setOpen] = useState(false)
  return (
    <>
      <button onClick={() => setOpen(true)}>開く</button>
      <PostComposerDialog open={open} onClose={() => setOpen(false)} onDone={vi.fn()} />
    </>
  )
}

// モーダルを開いて、本文を入れる。applyAccept: false は、「選べる種類」の絞り込みを外して、条件外のファイルも選べるようにする
async function openComposer() {
  const user = userEvent.setup({ applyAccept: false })
  render(<Harness />)
  await user.click(screen.getByRole('button', { name: '開く' }))
  const dialog = await screen.findByRole('dialog', { name: '投稿する' })
  await user.type(within(dialog).getByRole('textbox'), '本文')
  return { user, dialog, input: within(dialog).getByLabelText('画像ファイル') }
}

test('画像を選ぶとプレビューが出て、本文と一緒に送る', async () => {
  const { user, dialog, input } = await openComposer()

  await user.upload(input, png)
  expect(within(dialog).getByRole('img', { name: '選んだ画像のプレビュー' })).toHaveAttribute('src', 'blob:preview')

  await user.click(within(dialog).getByRole('button', { name: '投稿' }))
  await waitFor(() => expect(createPostMock).toHaveBeenCalledWith('本文', png))
})

test('画像を外すと、本文だけを送る', async () => {
  const { user, dialog, input } = await openComposer()
  await user.upload(input, png)

  await user.click(within(dialog).getByRole('button', { name: '画像を外す' }))
  expect(within(dialog).queryByRole('img', { name: '選んだ画像のプレビュー' })).not.toBeInTheDocument()
  expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:preview')

  await user.click(within(dialog).getByRole('button', { name: '投稿' }))
  await waitFor(() => expect(createPostMock.mock.calls).toEqual([['本文']]))
})

test.each([
  ['種類が違う', new File(['x'], 'a.txt', { type: 'text/plain' }), '画像は JPEG・PNG・GIF・WebP にしてください'],
  [
    '5MB を超える',
    new File([new Uint8Array(MAX_IMAGE_BYTES + 1)], 'a.png', { type: 'image/png' }),
    '画像は 5MB までです',
  ],
  ['空', new File([], 'a.png', { type: 'image/png' }), '画像のファイルが空です'],
])('%sファイルは、選んだ時点で理由を出し、前の画像も送らない', async (_name, bad, message) => {
  const { user, dialog, input } = await openComposer()
  await user.upload(input, png)

  await user.upload(input, bad)
  expect(within(dialog).getByText(message)).toBeInTheDocument()

  await user.click(within(dialog).getByRole('button', { name: '投稿' }))
  await waitFor(() => expect(createPostMock.mock.calls).toEqual([['本文']]))
})

test('閉じて開き直すと、選んだ画像は残らない', async () => {
  const { user, dialog, input } = await openComposer()
  await user.upload(input, png)

  await user.click(within(dialog).getByRole('button', { name: 'キャンセル' }))
  await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  await user.click(screen.getByRole('button', { name: '開く' }))

  const reopened = await screen.findByRole('dialog', { name: '投稿する' })
  expect(within(reopened).queryByRole('img')).not.toBeInTheDocument()
  expect(within(reopened).getByRole('button', { name: '画像を選ぶ' })).toBeInTheDocument()
})

test('編集では、画像を選べない', () => {
  render(<PostComposerDialog open editing={POST} onClose={vi.fn()} onDone={vi.fn()} />)

  expect(screen.queryByRole('button', { name: '画像を選ぶ' })).not.toBeInTheDocument()
})

test('投稿のカードに、画像を表示する。読み込めないときは、案内を出す', () => {
  render(<PostCard post={POST} />)
  const image = screen.getByRole('img', { name: 'デモの投稿「画像のある投稿」の画像' })
  expect(image).toHaveAttribute('src', POST.imageUrl)

  fireEvent.error(image)

  expect(screen.getByText('画像を表示できませんでした')).toBeInTheDocument()
})

test('画像のない投稿には、画像を出さない', () => {
  render(<PostCard post={{ ...POST, imageUrl: null }} />)

  expect(screen.queryByRole('img', { name: /の画像$/ })).not.toBeInTheDocument()
})
